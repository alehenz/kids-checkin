package kidscheckin.service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import kidscheckin.dao.PersonDAO;
import kidscheckin.db.DatabaseConnection;
import kidscheckin.model.Person;
import kidscheckin.model.enums.ClearanceStatus;
import kidscheckin.model.enums.Role;
import kidscheckin.model.workrequest.OnboardingStatus;
import kidscheckin.util.PasswordUtil;

/** Admin use cases: Register volunteer, Review volunteer (approve or reject), deactivate. */
public class VolunteerAdminService {

    private final PersonDAO personDAO;
    private final OnboardingService onboardingService;

    public VolunteerAdminService(PersonDAO personDAO, OnboardingService onboardingService) {
        this.personDAO = personDAO;
        this.onboardingService = onboardingService;
    }

    /** New volunteer who is not yet in the system. Starts as Pending. */
    public void registerVolunteer(Person admin, String firstName, String lastName, String email, String phone,
                                  String username, String password, String confirm) {
        AuthService.requireRole(admin, Role.ADMIN, "register volunteers");
        String first = Validation.required(firstName, "First name");
        String last = Validation.required(lastName, "Last name");
        String em = Validation.email(email);
        String ph = Validation.phone(phone);
        Validation.credentials(username, password, confirm);
        if (personDAO.usernameExists(username.trim())) {
            throw new BusinessRuleException("That username is taken.");
        }
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            int personId = personDAO.insert(new Person(0, null, first, last, null, em, ph));
            personDAO.addRole(personId, Role.VOLUNTEER);
            personDAO.insertVolunteer(personId);
            personDAO.insertAccount(personId, username.trim(), PasswordUtil.hash(password));
            onboardingService.recordAcceptedApplication(admin, personId);
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw RegistrationService.wrap(e, "Could not register volunteer.");
        }
    }

    /** An existing adult (often a parent) becomes a volunteer. One person, an extra role. */
    public void addVolunteerRole(Person admin, Person person) {
        AuthService.requireRole(admin, Role.ADMIN, "register volunteers");
        if (person == null) {
            throw new BusinessRuleException("Select a person.");
        }
        if (person.getVolunteerProfile() != null) {
            throw new BusinessRuleException(person.getFullName() + " already has a volunteer record ("
                    + person.getVolunteerProfile().getStatus() + ").");
        }
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            personDAO.addRole(person.getPersonId(), Role.VOLUNTEER);
            personDAO.insertVolunteer(person.getPersonId());
            onboardingService.recordAcceptedApplication(admin, person.getPersonId());
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw RegistrationService.wrap(e, "Could not add volunteer role.");
        }
    }

    public List<Person> searchAdults(Person admin, String term) {
        AuthService.requireRole(admin, Role.ADMIN, "search people");
        if (term == null || term.trim().length() < 2) {
            throw new BusinessRuleException("Type at least 2 letters.");
        }
        return personDAO.searchAdults(term);
    }

    public List<Person> getVolunteers(Person admin, ClearanceStatus status) {
        AuthService.requireRole(admin, Role.ADMIN, "view volunteers");
        return personDAO.findVolunteersByStatus(status);
    }

    /**
     * Review volunteer. Approval requires a disclosed Clear police result and a passed
     * interview; the check date recorded is the disclosure date.
     */
    public void review(Person admin, Person volunteer, boolean approve, LocalDate checkDate) {
        AuthService.requireRole(admin, Role.ADMIN, "review volunteers");
        if (volunteer == null || volunteer.getVolunteerProfile() == null) {
            throw new BusinessRuleException("Select a volunteer to review.");
        }
        if (volunteer.getPersonId() == admin.getPersonId()) {
            throw new BusinessRuleException("You cannot review your own clearance.");
        }
        if (volunteer.getVolunteerProfile().getStatus() != ClearanceStatus.PENDING) {
            throw new BusinessRuleException("Only Pending volunteers can be reviewed.");
        }
        if (approve) {
            OnboardingStatus status = onboardingService.getStatus(volunteer.getPersonId());
            // The approval gate: both enterprises must have done their part.
            if (!status.isDisclosedClear()) {
                throw new BusinessRuleException("Cannot approve: no Clear police result has been disclosed to the church.");
            }
            if (!status.isInterviewPassed()) {
                throw new BusinessRuleException("Cannot approve: the interview has not been completed as Passed.");
            }
            LocalDate disclosedOn = status.getDisclosure().getResolvedAt() != null
                    ? status.getDisclosure().getResolvedAt().toLocalDate() : LocalDate.now();
            personDAO.updateVolunteerStatus(volunteer.getPersonId(), ClearanceStatus.APPROVED,
                    disclosedOn, admin.getPersonId());
        } else {
            personDAO.updateVolunteerStatus(volunteer.getPersonId(), ClearanceStatus.REJECTED,
                    checkDate, admin.getPersonId());
        }
    }

    public void deactivate(Person admin, Person volunteer) {
        AuthService.requireRole(admin, Role.ADMIN, "deactivate volunteers");
        if (volunteer == null || volunteer.getVolunteerProfile() == null) {
            throw new BusinessRuleException("Select a volunteer.");
        }
        if (volunteer.getPersonId() == admin.getPersonId()) {
            throw new BusinessRuleException("You cannot deactivate yourself.");
        }
        personDAO.updateVolunteerStatus(volunteer.getPersonId(), ClearanceStatus.INACTIVE,
                volunteer.getVolunteerProfile().getCheckDate(), admin.getPersonId());
    }
}
