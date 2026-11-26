package kidscheckin.service;

import java.sql.SQLException;
import java.util.List;
import kidscheckin.dao.ChildDAO;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.HouseholdDAO;
import kidscheckin.dao.PersonDAO;
import kidscheckin.db.DatabaseConnection;
import kidscheckin.model.ChildForm;
import kidscheckin.model.Household;
import kidscheckin.model.Person;
import kidscheckin.model.enums.HouseholdStatus;
import kidscheckin.model.enums.Role;
import kidscheckin.util.PasswordUtil;

/**
 * Use cases: Register account (parent at home), Register family at counter
 * («extend» of Check in child), and claiming a counter registration later.
 */
public class RegistrationService {

    private final HouseholdDAO householdDAO;
    private final PersonDAO personDAO;
    private final ChildDAO childDAO;

    public RegistrationService(HouseholdDAO householdDAO, PersonDAO personDAO, ChildDAO childDAO) {
        this.householdDAO = householdDAO;
        this.personDAO = personDAO;
        this.childDAO = childDAO;
    }

    /** Parent registers at home: Active household, guardian, and login. Children are added after login. */
    public void registerParent(String householdName, String address, String firstName, String lastName,
                               String email, String phone, String username, String password, String confirm) {
        String hh = Validation.required(householdName, "Family name");
        String first = Validation.required(firstName, "First name");
        String last = Validation.required(lastName, "Last name");
        String ph = Validation.phone(phone);
        String em = Validation.required(Validation.email(email), "Email");
        Validation.credentials(username, password, confirm);
        if (personDAO.usernameExists(username.trim())) {
            throw new BusinessRuleException("That username is taken.");
        }
        if (personDAO.findUnclaimedGuardian(last, Validation.digits(ph)) != null) {
            throw new BusinessRuleException("A family with this last name and phone was already registered "
                    + "at the counter. Use 'Claim counter registration' instead, so no duplicate is created.");
        }

        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            int householdId = householdDAO.insert(hh, Validation.optional(address), HouseholdStatus.ACTIVE);
            int personId = personDAO.insert(new Person(0, householdId, first, last, null, em, ph));
            personDAO.addRole(personId, Role.GUARDIAN);
            personDAO.insertAccount(personId, username.trim(), PasswordUtil.hash(password));
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw wrap(e, "Registration failed and was rolled back.");
        }
    }

    /**
     * Volunteer registers a first-time family at the counter (alternate flow 1a).
     * Minimum data only; household stays Pending until a parent claims it.
     */
    public Household registerAtCounter(String householdName, String guardianFirst, String guardianLast,
                                       String phone, String email, List<ChildForm> children,
                                       boolean consent, Person volunteer) {
        if (volunteer == null || !volunteer.isApprovedVolunteer()) {
            throw new BusinessRuleException("Only approved volunteers can register families at the counter.");
        }
        String hh = Validation.required(householdName, "Family name");
        String first = Validation.required(guardianFirst, "Guardian first name");
        String last = Validation.required(guardianLast, "Guardian last name");
        String ph = Validation.phone(phone);
        String em = Validation.email(email);
        if (children == null || children.isEmpty()) {
            throw new BusinessRuleException("Add at least one child.");
        }
        // Validate every child before writing anything.
        for (ChildForm f : children) {
            Validation.toChild(0, 0, f, consent);
        }

        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            int householdId = householdDAO.insert(hh, null, HouseholdStatus.PENDING);
            int guardianId = personDAO.insert(new Person(0, householdId, first, last, null, em, ph));
            personDAO.addRole(guardianId, Role.GUARDIAN);
            for (ChildForm f : children) {
                // entered_by records the volunteer who typed the data, as consent evidence.
                childDAO.insert(Validation.toChild(0, householdId, f, consent), volunteer.getPersonId());
            }
            db.commit();
            Household created = householdDAO.findById(householdId);
            created.setChildren(childDAO.findByHousehold(householdId));
            return created;
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw wrap(e, "Counter registration failed and was rolled back.");
        }
    }

    /** A guardian registered at the counter (or added by a spouse) creates their own login. */
    public void claimAccount(String lastName, String phone, String username, String password, String confirm) {
        String last = Validation.required(lastName, "Last name");
        String ph = Validation.phone(phone);
        Validation.credentials(username, password, confirm);
        if (personDAO.usernameExists(username.trim())) {
            throw new BusinessRuleException("That username is taken.");
        }
        Person guardian = personDAO.findUnclaimedGuardian(last, Validation.digits(ph));
        if (guardian == null) {
            throw new BusinessRuleException("No unclaimed registration matches that last name and phone.");
        }
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            personDAO.insertAccount(guardian.getPersonId(), username.trim(), PasswordUtil.hash(password));
            if (guardian.getHouseholdId() != null) {
                householdDAO.updateStatus(guardian.getHouseholdId(), HouseholdStatus.ACTIVE);
            }
            db.commit();
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw wrap(e, "Could not create the login.");
        }
    }

    static RuntimeException wrap(Exception e, String message) {
        if (e instanceof BusinessRuleException) {
            return (BusinessRuleException) e;
        }
        return new DataAccessException(message, e);
    }
}
