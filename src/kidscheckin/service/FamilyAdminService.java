package kidscheckin.service;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.AuthorizedPickupDAO;
import kidscheckin.dao.ChildDAO;
import kidscheckin.dao.EnterpriseDAO;
import kidscheckin.dao.HouseholdCodeDAO;
import kidscheckin.dao.HouseholdDAO;
import kidscheckin.dao.PersonDAO;
import kidscheckin.dao.WorkRequestDAO;
import kidscheckin.db.DatabaseConnection;
import kidscheckin.model.Child;
import kidscheckin.model.Household;
import kidscheckin.model.Person;
import kidscheckin.model.enums.ClearanceStatus;
import kidscheckin.model.enums.OrganizationType;
import kidscheckin.model.enums.Role;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.workrequest.RemovalRequest;
import kidscheckin.model.workrequest.WorkRequest;

/**
 * Pastor-only record management: deactivate (soft delete), reactivate, permanent delete
 * for records with no history, merge duplicate families, and the Removal Request queue.
 * Parents can only REQUEST a removal (see FamilyService); they never delete.
 */
public class FamilyAdminService {

    private final HouseholdDAO householdDAO;
    private final PersonDAO personDAO;
    private final ChildDAO childDAO;
    private final AuthorizedPickupDAO pickupDAO;
    private final HouseholdCodeDAO codeDAO;
    private final WorkRequestDAO workRequestDAO;
    private final OnboardingService onboardingService;

    public FamilyAdminService(HouseholdDAO householdDAO, PersonDAO personDAO, ChildDAO childDAO,
                              AuthorizedPickupDAO pickupDAO, HouseholdCodeDAO codeDAO,
                              WorkRequestDAO workRequestDAO, OnboardingService onboardingService) {
        this.householdDAO = householdDAO;
        this.personDAO = personDAO;
        this.childDAO = childDAO;
        this.pickupDAO = pickupDAO;
        this.codeDAO = codeDAO;
        this.workRequestDAO = workRequestDAO;
        this.onboardingService = onboardingService;
    }

    // ------------------------------------------------------------------ reading

    public List<Household> search(Person admin, String term) {
        requireAdmin(admin);
        if (term == null || term.trim().length() < 2) {
            throw new BusinessRuleException("Type at least 2 letters of any family member's name.");
        }
        return householdDAO.searchAll(term);
    }

    public List<Child> getChildren(Person admin, Household h) {
        requireAdmin(admin);
        return childDAO.findAllByHousehold(h.getHouseholdId());
    }

    public List<Person> getMembers(Person admin, Household h) {
        requireAdmin(admin);
        return personDAO.findAllByHousehold(h.getHouseholdId());
    }

    public List<RemovalRequest> getRemovalQueue(Person admin) {
        requireAdmin(admin);
        List<RemovalRequest> open = new ArrayList<>();
        for (WorkRequest r : workRequestDAO.findByReceiverOrg(OrganizationType.PASTORAL_OFFICE)) {
            if (r instanceof RemovalRequest && r.getStatus() == WorkRequestStatus.SUBMITTED) {
                open.add((RemovalRequest) r);
            }
        }
        return open;
    }

    // --------------------------------------------------------------- children

    public void deactivateChild(Person admin, Child child, String reason) {
        requireAdmin(admin);
        requireChild(child);
        if (!child.isActive()) {
            throw new BusinessRuleException(child.getFullName() + " is already inactive.");
        }
        if (childDAO.isCheckedIn(child.getChildId())) {
            throw new BusinessRuleException(child.getFullName() + " is checked in right now. Check them out first.");
        }
        childDAO.deactivate(child.getChildId(), admin.getPersonId(), Validation.required(reason, "Reason"));
    }

    public void reactivateChild(Person admin, Child child) {
        requireAdmin(admin);
        requireChild(child);
        if (child.isActive()) {
            throw new BusinessRuleException(child.getFullName() + " is already active.");
        }
        childDAO.reactivate(child.getChildId());
    }

    /** Hard delete, only for mistakes with no history (for example a duplicate entered today). */
    public void deleteChild(Person admin, Child child) {
        requireAdmin(admin);
        requireChild(child);
        int history = childDAO.countHistory(child.getChildId());
        if (history > 0) {
            throw new BusinessRuleException(child.getFullName() + " has " + history + " history record(s) "
                    + "(attendance, incidents or requests). Deactivate instead, so the history is kept.");
        }
        childDAO.delete(child.getChildId());
    }

    // -------------------------------------------------------------- guardians

    public void deactivateGuardian(Person admin, Person guardian, String reason) {
        requireAdmin(admin);
        requirePerson(guardian);
        if (guardian.getPersonId() == admin.getPersonId()) {
            throw new BusinessRuleException("You cannot deactivate yourself.");
        }
        if (!guardian.isActive()) {
            throw new BusinessRuleException(guardian.getFullName() + " is already inactive.");
        }
        requireAnotherGuardian(guardian);
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            personDAO.deactivate(guardian.getPersonId(), admin.getPersonId(), Validation.required(reason, "Reason"));
            // A deactivated person can no longer serve either.
            if (guardian.getVolunteerProfile() != null
                    && guardian.getVolunteerProfile().getStatus() != ClearanceStatus.INACTIVE) {
                personDAO.updateVolunteerStatus(guardian.getPersonId(), ClearanceStatus.INACTIVE,
                        guardian.getVolunteerProfile().getCheckDate(), admin.getPersonId());
            }
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw RegistrationService.wrap(e, "Could not deactivate.");
        }
    }

    public void reactivateGuardian(Person admin, Person guardian) {
        requireAdmin(admin);
        requirePerson(guardian);
        if (guardian.isActive()) {
            throw new BusinessRuleException(guardian.getFullName() + " is already active.");
        }
        personDAO.reactivate(guardian.getPersonId());
    }

    public void deleteGuardian(Person admin, Person guardian) {
        requireAdmin(admin);
        requirePerson(guardian);
        if (guardian.getPersonId() == admin.getPersonId()) {
            throw new BusinessRuleException("You cannot delete yourself.");
        }
        int history = personDAO.countHistory(guardian.getPersonId());
        if (history > 0) {
            throw new BusinessRuleException(guardian.getFullName() + " has " + history + " history record(s). "
                    + "Deactivate instead, so the history is kept.");
        }
        if (guardian.isActive()) {
            requireAnotherGuardian(guardian);
        }
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            personDAO.delete(guardian.getPersonId());
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw RegistrationService.wrap(e, "Could not delete.");
        }
    }

    // ------------------------------------------------------------------- merge

    /**
     * Moves the duplicate's children, guardians, pickup list and codes onto the kept family,
     * then marks the duplicate as Merged (it is never deleted, so the move is traceable).
     */
    public void merge(Person admin, Household duplicate, Household keep) {
        requireAdmin(admin);
        if (duplicate == null || keep == null) {
            throw new BusinessRuleException("Select both families.");
        }
        if (duplicate.getHouseholdId() == keep.getHouseholdId()) {
            throw new BusinessRuleException("Choose two different families.");
        }
        if (!duplicate.isActive() || !keep.isActive()) {
            throw new BusinessRuleException("Only Active or Pending families can be merged.");
        }
        if (codeDAO.countSharedServices(duplicate.getHouseholdId(), keep.getHouseholdId()) > 0) {
            throw new BusinessRuleException("Both families checked in to the same service. "
                    + "Merging would combine two pickup codes, so it is blocked.");
        }
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            childDAO.moveToHousehold(duplicate.getHouseholdId(), keep.getHouseholdId());
            personDAO.moveToHousehold(duplicate.getHouseholdId(), keep.getHouseholdId());
            pickupDAO.moveToHousehold(duplicate.getHouseholdId(), keep.getHouseholdId());
            codeDAO.moveToHousehold(duplicate.getHouseholdId(), keep.getHouseholdId());
            householdDAO.markMerged(duplicate.getHouseholdId(), keep.getHouseholdId());
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw RegistrationService.wrap(e, "Merge failed and was rolled back.");
        }
    }

    // ------------------------------------------------------- removal requests

    /** Accepting deactivates the target (never a hard delete) in the same transaction. */
    public void acceptRemoval(Person admin, RemovalRequest request, String note) {
        requireAdmin(admin);
        if (request == null) {
            throw new BusinessRuleException("Select a removal request.");
        }
        String reason = "Removal requested by " + request.getSenderName()
                + (note == null || note.isBlank() ? "" : ". " + note.trim());
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            if (request.isForChild()) {
                Child c = childDAO.findById(request.getTargetChildId());
                if (c.isActive()) {
                    if (childDAO.isCheckedIn(c.getChildId())) {
                        throw new BusinessRuleException(c.getFullName() + " is checked in right now. Check them out first.");
                    }
                    childDAO.deactivate(c.getChildId(), admin.getPersonId(), reason);
                }
            } else {
                Person p = personDAO.findById(request.getTargetPersonId());
                if (p.isActive()) {
                    requireAnotherGuardian(p);
                    personDAO.deactivate(p.getPersonId(), admin.getPersonId(), reason);
                }
            }
            request.setResolution(note == null || note.isBlank() ? "Removed." : note.trim());
            onboardingService.transition(request, WorkRequestStatus.ACCEPTED);
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw RegistrationService.wrap(e, "Could not accept the removal request.");
        }
    }

    public void declineRemoval(Person admin, RemovalRequest request, String reason) {
        requireAdmin(admin);
        if (request == null) {
            throw new BusinessRuleException("Select a removal request.");
        }
        request.setResolution(Validation.required(reason, "A reason for the family"));
        onboardingService.transition(request, WorkRequestStatus.DECLINED);
    }

    // ------------------------------------------------------------------ helpers

    /** A family with active children must keep at least one active guardian who can pick them up. */
    private void requireAnotherGuardian(Person guardian) {
        if (guardian.getHouseholdId() == null || !guardian.hasRole(Role.GUARDIAN)) {
            return;
        }
        int otherGuardians = 0;
        for (Person p : personDAO.findByHousehold(guardian.getHouseholdId())) {
            if (p.getPersonId() != guardian.getPersonId() && p.hasRole(Role.GUARDIAN)) {
                otherGuardians++;
            }
        }
        if (otherGuardians == 0 && !childDAO.findByHousehold(guardian.getHouseholdId()).isEmpty()) {
            throw new BusinessRuleException(guardian.getFullName() + " is the only active guardian of children "
                    + "in this family. Add another guardian or deactivate the children first.");
        }
    }

    private void requireAdmin(Person admin) {
        AuthService.requireRole(admin, Role.ADMIN, "manage family records");
    }

    private void requireChild(Child c) {
        if (c == null) {
            throw new BusinessRuleException("Select a child.");
        }
    }

    private void requirePerson(Person p) {
        if (p == null) {
            throw new BusinessRuleException("Select a guardian.");
        }
    }
}
