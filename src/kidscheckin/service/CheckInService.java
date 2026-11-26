package kidscheckin.service;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import kidscheckin.dao.AttendanceDAO;
import kidscheckin.dao.ChildDAO;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.HouseholdCodeDAO;
import kidscheckin.dao.HouseholdDAO;
import kidscheckin.dao.RoomDAO;
import kidscheckin.db.DatabaseConnection;
import kidscheckin.model.Attendance;
import kidscheckin.model.Child;
import kidscheckin.model.Household;
import kidscheckin.model.HouseholdCode;
import kidscheckin.model.Person;
import kidscheckin.model.Room;
import kidscheckin.model.Service;
import kidscheckin.model.VolunteerAttendance;
import kidscheckin.model.enums.CodeStatus;
import kidscheckin.printing.TagPrinter;
import kidscheckin.util.CodeGenerator;

/** Use case: Check in child. All business rules for check-in live here. */
public class CheckInService {

    private static final int CODE_LENGTH = 4;

    private final HouseholdDAO householdDAO;
    private final ChildDAO childDAO;
    private final RoomDAO roomDAO;
    private final HouseholdCodeDAO codeDAO;
    private final AttendanceDAO attendanceDAO;
    private final TagPrinter printer;

    public CheckInService(HouseholdDAO householdDAO, ChildDAO childDAO, RoomDAO roomDAO,
                          HouseholdCodeDAO codeDAO, AttendanceDAO attendanceDAO, TagPrinter printer) {
        this.householdDAO = householdDAO;
        this.childDAO = childDAO;
        this.roomDAO = roomDAO;
        this.codeDAO = codeDAO;
        this.attendanceDAO = attendanceDAO;
        this.printer = printer;
    }

    /** Main flow step 1-2: search by any family member's name. */
    public List<Household> searchFamilies(String term) {
        if (term == null || term.trim().length() < 2) {
            throw new BusinessRuleException("Type at least 2 letters of any family member's name.");
        }
        List<Household> households = householdDAO.search(term);
        for (Household h : households) {
            h.setChildren(childDAO.findByHousehold(h.getHouseholdId()));
        }
        return households;
    }

    /** Main flow steps 3-7. Validates everything first, then writes in one transaction. */
    public CheckInResult checkIn(Household household, List<Child> selected, Service service,
                                 Person volunteer, VolunteerAttendance shift) {
        validatePreconditions(household, selected, service, volunteer, shift);
        Map<Child, Room> assignments = planRooms(household, selected, service);

        DatabaseConnection db = DatabaseConnection.getInstance();
        HouseholdCode code;
        try {
            db.beginTransaction();
            code = getOrCreateCode(household, service);
            for (Map.Entry<Child, Room> entry : assignments.entrySet()) {
                attendanceDAO.insert(Attendance.newCheckIn(entry.getKey().getChildId(),
                        entry.getValue().getRoomId(), code.getCodeId(), volunteer.getPersonId()));
            }
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            if (e instanceof BusinessRuleException) {
                throw (BusinessRuleException) e;
            }
            throw new DataAccessException("Check-in failed and was rolled back.", e);
        }

        // Print only after the data is safely saved.
        for (Map.Entry<Child, Room> entry : assignments.entrySet()) {
            printer.printChildTag(entry.getKey(), entry.getValue(), code, service, false);
        }
        printer.printParentTag(household, code, service, assignments.size(), false);
        return new CheckInResult(code, assignments);
    }

    /**
     * Alternate flow 6a: the printer failed after check-in was committed. The data is
     * already correct, so this only reads it and prints again. Nothing is written.
     * Tags are marked REPRINT; a duplicate parent tag is a second pickup credential.
     * Returns the number of child tags reprinted.
     */
    public int reprintTags(Household household, Service service, Person volunteer, VolunteerAttendance shift) {
        if (service == null || !service.isOpen()) {
            throw new BusinessRuleException("Reprinting is only possible for an open service.");
        }
        if (volunteer == null || !volunteer.isApprovedVolunteer()) {
            throw new BusinessRuleException("Only approved volunteers can reprint tags.");
        }
        if (shift == null || shift.getServiceId() != service.getServiceId()) {
            throw new BusinessRuleException("Start your volunteer shift for this service first.");
        }
        if (household == null) {
            throw new BusinessRuleException("Select a family.");
        }
        HouseholdCode code = codeDAO.findByHouseholdAndService(household.getHouseholdId(), service.getServiceId());
        if (code == null || !code.isActive()) {
            throw new BusinessRuleException(household.getName() + " has no active check-in for this service, "
                    + "so there is nothing to reprint.");
        }
        List<Attendance> checkedIn = attendanceDAO.findCheckedInByCode(code.getCodeId());
        if (checkedIn.isEmpty()) {
            throw new BusinessRuleException("No children are still checked in under this family's code.");
        }
        Map<Integer, Room> rooms = new HashMap<>();
        for (Room r : roomDAO.findAll()) {
            rooms.put(r.getRoomId(), r);
        }
        for (Attendance a : checkedIn) {
            printer.printChildTag(a.getChild(), rooms.get(a.getRoomId()), code, service, true);
        }
        printer.printParentTag(household, code, service, checkedIn.size(), true);
        return checkedIn.size();
    }

    private void validatePreconditions(Household household, List<Child> selected, Service service,
                                       Person volunteer, VolunteerAttendance shift) {
        if (service == null || !service.isOpen()) {
            throw new BusinessRuleException("Check-in is only possible for an open service.");
        }
        if (volunteer == null || !volunteer.isApprovedVolunteer()) {
            throw new BusinessRuleException("Only approved volunteers can check children in.");
        }
        if (shift == null || shift.getServiceId() != service.getServiceId()) {
            throw new BusinessRuleException("Start your volunteer shift for this service first.");
        }
        if (household == null) {
            throw new BusinessRuleException("Select a family.");
        }
        if (selected == null || selected.isEmpty()) {
            throw new BusinessRuleException("Select at least one child.");
        }
        for (Child child : selected) {
            // Consistency rule from the data model: the child must belong to this household.
            if (child.getHouseholdId() != household.getHouseholdId()) {
                throw new BusinessRuleException(child.getFullName() + " is not in the "
                        + household.getName() + " household.");
            }
            if (attendanceDAO.isChildCheckedIn(child.getChildId(), service.getServiceId())) {
                throw new BusinessRuleException(child.getFullName()
                        + " is already checked in for this service.");
            }
        }
    }

    /** Assigns a room by age on the service date, respecting room capacity. */
    private Map<Child, Room> planRooms(Household household, List<Child> selected, Service service) {
        List<Room> rooms = roomDAO.findAll();
        Map<Integer, Integer> pendingPerRoom = new HashMap<>();
        Map<Child, Room> assignments = new LinkedHashMap<>();

        for (Child child : selected) {
            int age = child.getAgeOn(service.getStart().toLocalDate());
            if (age == 1 && !child.isWalking()) {
                throw new BusinessRuleException(child.getFullName()
                        + " is 1 but not yet walking; the toddler room requires walking children.");
            }
            Room room = null;
            for (Room r : rooms) {
                if (r.accepts(age)) {
                    room = r;
                    break;
                }
            }
            if (room == null) {
                throw new BusinessRuleException(child.getFullName() + " is " + age
                        + ". This program serves ages 1 to 12 only.");
            }
            int pending = pendingPerRoom.getOrDefault(room.getRoomId(), 0);
            int current = attendanceDAO.countCheckedInRoom(room.getRoomId(), service.getServiceId());
            if (current + pending >= room.getCapacity()) {
                throw new BusinessRuleException(room.getName() + " is at capacity ("
                        + room.getCapacity() + "). Contact the kids ministry lead.");
            }
            pendingPerRoom.put(room.getRoomId(), pending + 1);
            assignments.put(child, room);
        }
        return assignments;
    }

    /** One code per household per service: reuse it if it exists, reactivate it if it expired. */
    private HouseholdCode getOrCreateCode(Household household, Service service) {
        HouseholdCode existing = codeDAO.findByHouseholdAndService(household.getHouseholdId(), service.getServiceId());
        if (existing != null) {
            if (existing.getStatus() == CodeStatus.VOID) {
                throw new BusinessRuleException("This family's code was voided for this service. "
                        + "An admin must review before check-in.");
            }
            if (existing.getStatus() == CodeStatus.EXPIRED) {
                codeDAO.updateStatus(existing.getCodeId(), CodeStatus.ACTIVE);
                existing.setStatus(CodeStatus.ACTIVE);
            }
            return existing;
        }
        String newCode;
        do {
            newCode = CodeGenerator.newCode(CODE_LENGTH);
        } while (codeDAO.findByCode(service.getServiceId(), newCode) != null);
        return codeDAO.insert(household.getHouseholdId(), service.getServiceId(), newCode);
    }
}
