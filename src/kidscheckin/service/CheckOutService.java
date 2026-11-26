package kidscheckin.service;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.AttendanceDAO;
import kidscheckin.dao.AuthorizedPickupDAO;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.HouseholdCodeDAO;
import kidscheckin.dao.PersonDAO;
import kidscheckin.db.DatabaseConnection;
import kidscheckin.model.Attendance;
import kidscheckin.model.AuthorizedPickup;
import kidscheckin.model.Household;
import kidscheckin.model.HouseholdCode;
import kidscheckin.model.Person;
import kidscheckin.model.Room;
import kidscheckin.model.Service;
import kidscheckin.model.enums.CodeStatus;
import kidscheckin.model.enums.IncidentType;
import kidscheckin.model.enums.Role;

/**
 * Use case: Check out child, including Verify pickup code («include»)
 * and alternate flow 2b, the no-code override with a second approver.
 */
public class CheckOutService {

    private final HouseholdCodeDAO codeDAO;
    private final AttendanceDAO attendanceDAO;
    private final PersonDAO personDAO;
    private final AuthorizedPickupDAO pickupDAO;
    private final IncidentService incidentService;
    private final AuthService authService;

    public CheckOutService(HouseholdCodeDAO codeDAO, AttendanceDAO attendanceDAO, PersonDAO personDAO,
                           AuthorizedPickupDAO pickupDAO, IncidentService incidentService, AuthService authService) {
        this.codeDAO = codeDAO;
        this.attendanceDAO = attendanceDAO;
        this.personDAO = personDAO;
        this.pickupDAO = pickupDAO;
        this.incidentService = incidentService;
        this.authService = authService;
    }

    // ---------------------------------------------------------------- main flow

    /** Verify pickup code. Returns the children this code can pick up from this room. */
    public CodeLookup verifyCode(String typedCode, Service service, Room room) {
        requireContext(service, room);
        if (typedCode == null || typedCode.isBlank()) {
            throw new BusinessRuleException("Scan or type the pickup code.");
        }
        HouseholdCode code = codeDAO.findByCode(service.getServiceId(), typedCode);
        if (code == null || !code.isActive()) {
            throw new BusinessRuleException("Code not valid for this service. Do NOT release the child. "
                    + "Rescan once; if it still fails, use 'No valid code' to verify photo ID.");
        }
        List<Attendance> here = attendanceDAO.findCheckedInByCodeAndRoom(code.getCodeId(), room.getRoomId());
        if (here.isEmpty()) {
            List<String> otherRooms = attendanceDAO.findRoomNamesWithCheckedInChildren(code.getCodeId());
            if (otherRooms.isEmpty()) {
                throw new BusinessRuleException("No children are checked in under this code.");
            }
            throw new BusinessRuleException("No children under this code are in " + room.getName()
                    + ". Children under this code are in: " + String.join(", ", otherRooms) + ".");
        }
        return new CodeLookup(code, here);
    }

    /** Checks out the confirmed children. Returns true if the code expired as a result. */
    public boolean checkOut(CodeLookup lookup, List<Attendance> confirmed, Person volunteer) {
        if (confirmed == null || confirmed.isEmpty()) {
            throw new BusinessRuleException("Select the children leaving now.");
        }
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            for (Attendance a : confirmed) {
                if (a.getCodeId() != lookup.getCode().getCodeId()) {
                    throw new BusinessRuleException(a + " does not belong to this code.");
                }
                if (!attendanceDAO.checkOut(a.getAttendanceId(), volunteer.getPersonId())) {
                    throw new BusinessRuleException(a + " was already checked out.");
                }
            }
            boolean expired = expireIfEmpty(lookup.getCode().getCodeId());
            db.commit();
            return expired;
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw RegistrationService.wrap(e, "Checkout failed and was rolled back.");
        }
    }

    // --------------------------------------------------------- alternate flow 2b

    /** Children of a household checked in to this room, for the no-code flow. */
    public List<Attendance> findChildrenForOverride(Household household, Service service, Room room) {
        requireContext(service, room);
        if (household == null) {
            throw new BusinessRuleException("Select the family.");
        }
        List<Attendance> list = attendanceDAO.findCheckedInByHouseholdAndRoom(
                household.getHouseholdId(), service.getServiceId(), room.getRoomId());
        if (list.isEmpty()) {
            throw new BusinessRuleException("No children from " + household.getName()
                    + " are checked in to " + room.getName() + ".");
        }
        return list;
    }

    /** Result of comparing the name on a photo ID with the household's records. */
    public enum PickupCheck { GUARDIAN, AUTHORIZED, RESTRICTED, NOT_AUTHORIZED }

    public PickupCheck checkPickupPerson(Household household, String nameOnId) {
        String key = Validation.nameKey(nameOnId);
        List<AuthorizedPickup> pickups = pickupDAO.findByHousehold(household.getHouseholdId());
        // Restricted is checked FIRST: a "do not release" entry wins over everything.
        for (AuthorizedPickup p : pickups) {
            if (p.isRestricted() && Validation.nameKey(p.getFullName()).equals(key)) {
                return PickupCheck.RESTRICTED;
            }
        }
        for (Person g : personDAO.findByHousehold(household.getHouseholdId())) {
            if (g.hasRole(Role.GUARDIAN) && Validation.nameKey(g.getFullName()).equals(key)) {
                return PickupCheck.GUARDIAN;
            }
        }
        for (AuthorizedPickup p : pickups) {
            if (!p.isRestricted() && Validation.nameKey(p.getFullName()).equals(key)) {
                return PickupCheck.AUTHORIZED;
            }
        }
        return PickupCheck.NOT_AUTHORIZED;
    }

    /**
     * No-code checkout. Refusals record an incident and throw. Success requires an Admin
     * approver who is not the volunteer doing the checkout (two-person rule).
     * Returns true if the household code expired as a result.
     */
    public boolean overrideCheckOut(Household household, List<Attendance> confirmed, String nameOnId,
                                    boolean wrongCodePresented, String approverUsername, String approverPassword,
                                    String note, Person volunteer, Service service, Room room) {
        requireContext(service, room);
        if (confirmed == null || confirmed.isEmpty()) {
            throw new BusinessRuleException("Select the children to release.");
        }
        String idName = Validation.required(nameOnId, "Name on the photo ID");
        Integer firstChild = confirmed.get(0).getChildId();

        PickupCheck check = checkPickupPerson(household, idName);
        if (check == PickupCheck.RESTRICTED) {
            incidentService.record(service.getServiceId(), room.getRoomId(), firstChild, volunteer.getPersonId(),
                    IncidentType.UNAUTHORIZED_PICKUP, "RESTRICTED person '" + idName + "' attempted pickup of "
                    + household.getName() + " children without a valid code.");
            throw new BusinessRuleException("DO NOT RELEASE. '" + idName + "' is on this family's "
                    + "do-not-release list. Keep the children in the room and notify an admin now. "
                    + "An incident has been recorded.");
        }
        if (check == PickupCheck.NOT_AUTHORIZED) {
            incidentService.record(service.getServiceId(), room.getRoomId(), firstChild, volunteer.getPersonId(),
                    IncidentType.UNAUTHORIZED_PICKUP, "'" + idName + "' is not a guardian or authorized pickup for "
                    + household.getName() + "; release refused.");
            throw new BusinessRuleException("Do not release. '" + idName + "' is not a guardian or on the "
                    + "pickup list. Call a guardian: " + guardianPhones(household) + ". An incident has been recorded.");
        }

        Person approver = authService.authenticate(approverUsername, approverPassword);
        if (!approver.hasRole(Role.ADMIN)) {
            throw new BusinessRuleException("The approver must be an admin.");
        }
        if (approver.getPersonId() == volunteer.getPersonId()) {
            throw new BusinessRuleException("A second person must approve. You cannot approve your own override.");
        }

        String fullNote = (check == PickupCheck.GUARDIAN ? "Guardian" : "Authorized pickup")
                + ", photo ID verified." + (note == null || note.isBlank() ? "" : " " + note.trim());
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            Integer codeId = null;
            for (Attendance a : confirmed) {
                if (a.getChild() == null || a.getChild().getHouseholdId() != household.getHouseholdId()) {
                    throw new BusinessRuleException(a + " is not in this family.");
                }
                if (!attendanceDAO.overrideCheckOut(a.getAttendanceId(), volunteer.getPersonId(),
                        approver.getPersonId(), idName, fullNote)) {
                    throw new BusinessRuleException(a + " was already checked out.");
                }
                codeId = a.getCodeId();
            }
            boolean expired = codeId != null && expireIfEmpty(codeId);
            db.commit();
            if (wrongCodePresented) {
                incidentService.record(service.getServiceId(), room.getRoomId(), firstChild, volunteer.getPersonId(),
                        IncidentType.CODE_MISMATCH, "A non-matching code was presented by '" + idName
                        + "'. Released after ID check, approved by " + approver.getFullName() + ".");
            }
            return expired;
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            if (e instanceof BusinessRuleException) {
                throw (BusinessRuleException) e;
            }
            throw new DataAccessException("Override checkout failed and was rolled back.", e);
        }
    }

    // ------------------------------------------------------------------ helpers

    private boolean expireIfEmpty(int codeId) {
        if (attendanceDAO.countCheckedInByCode(codeId) == 0) {
            codeDAO.updateStatus(codeId, CodeStatus.EXPIRED);
            return true;
        }
        return false;
    }

    private String guardianPhones(Household household) {
        List<String> phones = new ArrayList<>();
        for (Person p : personDAO.findByHousehold(household.getHouseholdId())) {
            if (p.hasRole(Role.GUARDIAN)) {
                phones.add(p.getFullName() + " " + p.getPhone());
            }
        }
        return phones.isEmpty() ? "none on file" : String.join(", ", phones);
    }

    private void requireContext(Service service, Room room) {
        if (service == null) {
            throw new BusinessRuleException("Start your shift for a service first.");
        }
        if (room == null) {
            throw new BusinessRuleException("Select the room you are checking children out of.");
        }
    }

    /** Result of verifying a code: the code and the children it covers in this room. */
    public static class CodeLookup {
        private final HouseholdCode code;
        private final List<Attendance> children;

        public CodeLookup(HouseholdCode code, List<Attendance> children) {
            this.code = code;
            this.children = children;
        }

        public HouseholdCode getCode() { return code; }
        public List<Attendance> getChildren() { return children; }
    }
}
