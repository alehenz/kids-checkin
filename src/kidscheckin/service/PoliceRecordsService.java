package kidscheckin.service;

import java.sql.SQLException;
import java.util.List;
import kidscheckin.dao.PersonDAO;
import kidscheckin.dao.WorkRequestDAO;
import kidscheckin.db.DatabaseConnection;
import kidscheckin.model.Person;
import kidscheckin.model.enums.CheckResult;
import kidscheckin.model.enums.OrganizationType;
import kidscheckin.model.enums.Role;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.workrequest.DisclosureRequest;
import kidscheckin.model.workrequest.PoliceCheckRequest;
import kidscheckin.model.workrequest.WorkRequest;

/**
 * Police-side processing (second enterprise). Hierarchy: the supervisor assigns
 * checks to clerks and releases their results; clerks complete the checks.
 * In production this module would be replaced by an integration with the police
 * service's own portal.
 */
public class PoliceRecordsService {

    private final WorkRequestDAO workRequestDAO;
    private final PersonDAO personDAO;
    private final OnboardingService onboardingService;

    public PoliceRecordsService(WorkRequestDAO workRequestDAO, PersonDAO personDAO, OnboardingService onboardingService) {
        this.workRequestDAO = workRequestDAO;
        this.personDAO = personDAO;
        this.onboardingService = onboardingService;
    }

    public List<WorkRequest> getUnitQueue(Person staff) {
        requireStaff(staff);
        return workRequestDAO.findByReceiverOrg(OrganizationType.RECORDS_CHECK_UNIT);
    }

    public List<Person> getClerks(Person supervisor) {
        AuthService.requireRole(supervisor, Role.POLICE_SUPERVISOR, "assign checks");
        return personDAO.findByRole(Role.POLICE_CLERK);
    }

    public void assign(Person supervisor, WorkRequest request, Person clerk) {
        AuthService.requireRole(supervisor, Role.POLICE_SUPERVISOR, "assign checks");
        PoliceCheckRequest check = asCheck(request);
        if (clerk == null || !clerk.hasRole(Role.POLICE_CLERK)) {
            throw new BusinessRuleException("Select a records clerk.");
        }
        check.setAssignedTo(clerk.getPersonId());
        onboardingService.transition(check, WorkRequestStatus.ASSIGNED);
    }

    public void complete(Person clerk, WorkRequest request, CheckResult result, String notes) {
        PoliceCheckRequest check = asCheck(request);
        if (clerk == null || check.getAssignedTo() == null || check.getAssignedTo() != clerk.getPersonId()) {
            throw new BusinessRuleException("Only the clerk assigned to this check can complete it.");
        }
        if (result == null) {
            throw new BusinessRuleException("Select the check result.");
        }
        check.setResult(result);
        check.setResolution(Validation.required(notes, "Clerk notes"));
        onboardingService.transition(check, WorkRequestStatus.COMPLETED);
    }

    /** Supervisor review before the result reaches the applicant. Not the same person who did the check. */
    public void release(Person supervisor, WorkRequest request) {
        AuthService.requireRole(supervisor, Role.POLICE_SUPERVISOR, "release results");
        PoliceCheckRequest check = asCheck(request);
        if (check.getAssignedTo() != null && check.getAssignedTo() == supervisor.getPersonId()) {
            throw new BusinessRuleException("A result must be released by someone other than the person who completed it.");
        }
        onboardingService.transition(check, WorkRequestStatus.RELEASED);
    }

    /** Copies the result from the police record into the disclosure: the applicant never touches it. */
    public void processDisclosure(Person staff, WorkRequest request) {
        requireStaff(staff);
        if (!(request instanceof DisclosureRequest)) {
            throw new BusinessRuleException("Select a disclosure request.");
        }
        DisclosureRequest d = (DisclosureRequest) request;
        WorkRequest original = workRequestDAO.findById(d.getPoliceCheckId());
        if (!(original instanceof PoliceCheckRequest)
                || original.getStatus() != WorkRequestStatus.RELEASED
                || original.getSubjectId() != d.getSubjectId()) {
            throw new BusinessRuleException("The related police check is not a released check for this applicant.");
        }
        PoliceCheckRequest check = (PoliceCheckRequest) original;
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            d.setDisclosedResult(check.getResult());
            d.setResolution("Released to the church by " + staff.getFullName() + " with the applicant's consent. "
                    + check.getResolution());
            d.setAssignedTo(staff.getPersonId());
            onboardingService.transition(d, WorkRequestStatus.DISCLOSED);
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw RegistrationService.wrap(e, "Could not process the disclosure.");
        }
    }

    private PoliceCheckRequest asCheck(WorkRequest request) {
        if (!(request instanceof PoliceCheckRequest)) {
            throw new BusinessRuleException("Select a police check request.");
        }
        return (PoliceCheckRequest) request;
    }

    private void requireStaff(Person p) {
        if (p == null || !(p.hasRole(Role.POLICE_CLERK) || p.hasRole(Role.POLICE_SUPERVISOR))) {
            throw new BusinessRuleException("Only Records Check Unit staff can do this.");
        }
    }
}
