package kidscheckin.service;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import kidscheckin.dao.EnterpriseDAO;
import kidscheckin.dao.PersonDAO;
import kidscheckin.dao.WorkRequestDAO;
import kidscheckin.db.DatabaseConnection;
import kidscheckin.model.Enterprise;
import kidscheckin.model.Person;
import kidscheckin.model.enums.ClearanceStatus;
import kidscheckin.model.enums.EnterpriseType;
import kidscheckin.model.enums.InterviewOutcome;
import kidscheckin.model.enums.OrganizationType;
import kidscheckin.model.enums.Role;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.workrequest.DisclosureRequest;
import kidscheckin.model.workrequest.InterviewRequest;
import kidscheckin.model.workrequest.OnboardingStatus;
import kidscheckin.model.workrequest.PoliceCheckRequest;
import kidscheckin.model.workrequest.VolunteerApplicationRequest;
import kidscheckin.model.workrequest.WorkRequest;

/**
 * Church-side volunteer onboarding, built entirely on work requests:
 * application and interview (inside the church), police check and disclosure consent
 * (sent to the police service).
 */
public class OnboardingService {

    private final WorkRequestDAO workRequestDAO;
    private final EnterpriseDAO enterpriseDAO;
    private final PersonDAO personDAO;

    public OnboardingService(WorkRequestDAO workRequestDAO, EnterpriseDAO enterpriseDAO, PersonDAO personDAO) {
        this.workRequestDAO = workRequestDAO;
        this.enterpriseDAO = enterpriseDAO;
        this.personDAO = personDAO;
    }

    // ------------------------------------------------------------------ status

    /** Latest request of each type for a person (lists come newest first). */
    public OnboardingStatus getStatus(int personId) {
        VolunteerApplicationRequest app = null;
        PoliceCheckRequest check = null;
        DisclosureRequest disclosure = null;
        InterviewRequest interview = null;
        for (WorkRequest r : workRequestDAO.findBySubject(personId)) {
            if (r instanceof VolunteerApplicationRequest && app == null) {
                app = (VolunteerApplicationRequest) r;
            } else if (r instanceof PoliceCheckRequest && check == null) {
                check = (PoliceCheckRequest) r;
            } else if (r instanceof DisclosureRequest && disclosure == null) {
                disclosure = (DisclosureRequest) r;
            } else if (r instanceof InterviewRequest && interview == null) {
                interview = (InterviewRequest) r;
            }
        }
        // A disclosure only counts for the CURRENT police check.
        if (disclosure != null && (check == null || disclosure.getPoliceCheckId() != check.getRequestId())) {
            disclosure = null;
        }
        return new OnboardingStatus(app, check, disclosure, interview);
    }

    /** Reloads a person so roles and clearance changed by others (e.g. accepted application) are current. */
    public Person reload(Person p) {
        return personDAO.findById(p.getPersonId());
    }

    public List<WorkRequest> getMyRequests(Person me) {
        return workRequestDAO.findBySubject(me.getPersonId());
    }

    // ------------------------------------------------------- applicant actions

    /** Work request: Volunteer application (applicant -> Pastoral Office). */
    public void apply(Person applicant, String message) {
        if (applicant.hasRole(Role.VOLUNTEER)) {
            throw new BusinessRuleException("You are already registered as a volunteer.");
        }
        OnboardingStatus s = getStatus(applicant.getPersonId());
        if (s.getApplication() != null && s.getApplication().isOpen()) {
            throw new BusinessRuleException("Your application is already with the pastoral office.");
        }
        VolunteerApplicationRequest r = new VolunteerApplicationRequest();
        r.setSenderId(applicant.getPersonId());
        r.setSubjectId(applicant.getPersonId());
        r.setReceiverOrgId(orgId(OrganizationType.PASTORAL_OFFICE));
        r.setMessage(Validation.required(message, "Tell the pastor why you would like to serve"));
        workRequestDAO.insert(r);
    }

    /** Work request: Police check (volunteer -> police Records Check Unit). Cross-enterprise. */
    public void submitPoliceCheck(Person volunteer, boolean feePaid, boolean consentToCheck) {
        requirePendingVolunteer(volunteer);
        OnboardingStatus s = getStatus(volunteer.getPersonId());
        if (!s.isApplicationAccepted()) {
            throw new BusinessRuleException("Your volunteer application must be accepted first.");
        }
        if (s.getPoliceCheck() != null && s.getPoliceCheck().isOpen()) {
            throw new BusinessRuleException("You already have a police check in progress.");
        }
        if (!consentToCheck) {
            // The Police Record Checks Reform Act requires written consent to the check itself.
            throw new BusinessRuleException("You must consent to the vulnerable sector check.");
        }
        if (!feePaid) {
            throw new BusinessRuleException("The police check fee must be paid before submitting.");
        }
        String code = getChurch().getPoliceOrgCode();
        if (code == null || code.isBlank()) {
            throw new BusinessRuleException("The church has not set its police organization code yet. "
                    + "Ask the pastor to enter it in Church settings.");
        }
        PoliceCheckRequest r = new PoliceCheckRequest();
        r.setSenderId(volunteer.getPersonId());
        r.setSubjectId(volunteer.getPersonId());
        r.setReceiverOrgId(orgId(OrganizationType.RECORDS_CHECK_UNIT));
        r.setFeePaid(true);
        r.setOrgCode(code);
        r.setMessage("Vulnerable sector check for volunteering with children.");
        workRequestDAO.insert(r);
    }

    /** Work request: Disclosure consent (volunteer -> police). The police release the result. */
    public void consentToDisclose(Person volunteer) {
        requirePendingVolunteer(volunteer);
        OnboardingStatus s = getStatus(volunteer.getPersonId());
        if (!s.isResultReleasedToApplicant()) {
            throw new BusinessRuleException("You can consent to sharing once the police have released your result to you.");
        }
        if (s.getDisclosure() != null) {
            throw new BusinessRuleException("You have already consented to share this result.");
        }
        DisclosureRequest r = new DisclosureRequest();
        r.setSenderId(volunteer.getPersonId());
        r.setSubjectId(volunteer.getPersonId());
        r.setReceiverOrgId(orgId(OrganizationType.RECORDS_CHECK_UNIT));
        r.setPoliceCheckId(s.getPoliceCheck().getRequestId());
        r.setMessage("I consent to the disclosure of this result to " + getChurch().getName() + ".");
        workRequestDAO.insert(r);
    }

    public void confirmInterview(Person volunteer, InterviewRequest interview) {
        if (interview == null || interview.getAssignedTo() == null
                || interview.getAssignedTo() != volunteer.getPersonId()) {
            throw new BusinessRuleException("Select your own interview to confirm.");
        }
        transition(interview, WorkRequestStatus.CONFIRMED);
    }

    // ---------------------------------------------------------- pastor actions

    public List<WorkRequest> getPastoralQueue(Person pastor) {
        AuthService.requireRole(pastor, Role.ADMIN, "view the pastoral queue");
        return workRequestDAO.findByReceiverOrg(OrganizationType.PASTORAL_OFFICE);
    }

    /** Accepting adds the Volunteer role and a Pending clearance in one transaction. */
    public void acceptApplication(Person pastor, VolunteerApplicationRequest app, String reply) {
        AuthService.requireRole(pastor, Role.ADMIN, "accept applications");
        if (app == null) {
            throw new BusinessRuleException("Select an application.");
        }
        Person applicant = personDAO.findById(app.getSubjectId());
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            app.setResolution(Validation.optional(reply));
            transition(app, WorkRequestStatus.ACCEPTED);
            personDAO.addRole(applicant.getPersonId(), Role.VOLUNTEER);
            if (applicant.getVolunteerProfile() == null) {
                personDAO.insertVolunteer(applicant.getPersonId());
            }
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw RegistrationService.wrap(e, "Could not accept the application.");
        }
    }

    public void declineApplication(Person pastor, VolunteerApplicationRequest app, String reason) {
        AuthService.requireRole(pastor, Role.ADMIN, "decline applications");
        if (app == null) {
            throw new BusinessRuleException("Select an application.");
        }
        app.setResolution(Validation.required(reason, "A reason for the applicant"));
        transition(app, WorkRequestStatus.DECLINED);
    }

    /** Used when the pastor registers a volunteer directly: records an accepted application. */
    void recordAcceptedApplication(Person pastor, int volunteerId) {
        VolunteerApplicationRequest r = new VolunteerApplicationRequest();
        r.setSenderId(pastor.getPersonId());
        r.setSubjectId(volunteerId);
        r.setReceiverOrgId(orgId(OrganizationType.PASTORAL_OFFICE));
        r.setMessage("Registered directly by " + pastor.getFullName() + ".");
        r.moveTo(WorkRequestStatus.ACCEPTED);
        r.setResolution("Accepted at registration.");
        workRequestDAO.insert(r);
    }

    /** Work request: Interview (pastor -> volunteer). */
    public void scheduleInterview(Person pastor, Person volunteer, LocalDateTime when, String note) {
        AuthService.requireRole(pastor, Role.ADMIN, "schedule interviews");
        requirePendingVolunteer(volunteer);
        if (when == null || when.isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Choose a future date and time for the interview.");
        }
        OnboardingStatus s = getStatus(volunteer.getPersonId());
        if (s.getInterview() != null && s.getInterview().isOpen()) {
            throw new BusinessRuleException(volunteer.getFullName() + " already has an interview scheduled.");
        }
        InterviewRequest r = new InterviewRequest();
        r.setSenderId(pastor.getPersonId());
        r.setSubjectId(volunteer.getPersonId());
        r.setAssignedTo(volunteer.getPersonId());
        r.setReceiverOrgId(orgId(OrganizationType.KIDS_MINISTRY));
        r.setScheduledAt(when);
        r.setMessage(Validation.optional(note));
        workRequestDAO.insert(r);
    }

    public void completeInterview(Person pastor, InterviewRequest interview, InterviewOutcome outcome, String notes) {
        AuthService.requireRole(pastor, Role.ADMIN, "record interview outcomes");
        if (interview == null) {
            throw new BusinessRuleException("This volunteer has no interview to complete.");
        }
        if (outcome == null) {
            throw new BusinessRuleException("Select the interview outcome.");
        }
        interview.setOutcome(outcome);
        interview.setResolution(Validation.required(notes, "Interview notes"));
        transition(interview, WorkRequestStatus.COMPLETED);
    }

    public void cancelInterview(Person pastor, InterviewRequest interview) {
        AuthService.requireRole(pastor, Role.ADMIN, "cancel interviews");
        if (interview == null) {
            throw new BusinessRuleException("This volunteer has no interview to cancel.");
        }
        transition(interview, WorkRequestStatus.CANCELLED);
    }

    // ---------------------------------------------------------- church settings

    public Enterprise getChurch() {
        return enterpriseDAO.findByType(EnterpriseType.CHURCH);
    }

    public void setPoliceOrgCode(Person pastor, String code) {
        AuthService.requireRole(pastor, Role.ADMIN, "change church settings");
        String c = Validation.required(code, "Police organization code").toUpperCase();
        if (!c.matches("[A-Z0-9-]{4,20}")) {
            throw new BusinessRuleException("The code should be 4 to 20 letters, digits or dashes.");
        }
        enterpriseDAO.updatePoliceOrgCode(getChurch().getEnterpriseId(), c);
    }

    // ------------------------------------------------------------------ helpers

    private void requirePendingVolunteer(Person p) {
        if (p == null || p.getVolunteerProfile() == null) {
            throw new BusinessRuleException("This person is not registered as a volunteer yet.");
        }
        if (p.getVolunteerProfile().getStatus() != ClearanceStatus.PENDING) {
            throw new BusinessRuleException(p.getFullName() + "'s clearance is "
                    + p.getVolunteerProfile().getStatus() + "; onboarding steps apply to Pending volunteers.");
        }
    }

    private int orgId(OrganizationType type) {
        return enterpriseDAO.findOrganization(type).getOrgId();
    }

    /** Moves a request through its lifecycle and saves it, guarding against double processing. */
    void transition(WorkRequest r, WorkRequestStatus next) {
        WorkRequestStatus before = r.getStatus();
        if (!r.canMoveTo(next)) {
            throw new BusinessRuleException(r.getType() + " is " + before + " and cannot become " + next + ".");
        }
        r.moveTo(next);
        if (!workRequestDAO.update(r, before)) {
            throw new BusinessRuleException("This request was changed by someone else. Refresh and try again.");
        }
    }
}
