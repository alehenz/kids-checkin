package kidscheckin.service;

import kidscheckin.dao.PersonDAO;
import kidscheckin.model.Person;
import kidscheckin.model.enums.Role;
import kidscheckin.util.PasswordUtil;

public class AuthService {

    private final PersonDAO personDAO;

    public AuthService(PersonDAO personDAO) {
        this.personDAO = personDAO;
    }

    /** Verifies credentials only. Also used to confirm a second person (override approver). */
    public Person authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new BusinessRuleException("Enter a username and password.");
        }
        String hash = personDAO.findPasswordHash(username.trim());
        // Same message for unknown user and wrong password: don't reveal which one failed.
        if (!PasswordUtil.matches(password, hash)) {
            throw new BusinessRuleException("Invalid username or password.");
        }
        return personDAO.findByUsername(username.trim());
    }

    public Person login(String username, String password) {
        Person person = authenticate(username, password);
        if (!person.isActive()) {
            throw new BusinessRuleException("This account has been deactivated. Contact the church office.");
        }
        if (person.getRoles().isEmpty()) {
            throw new BusinessRuleException("This account has no role assigned. Contact the church office.");
        }
        return person;
    }

    /** Guard used by services: throws unless the person holds the role. */
    static void requireRole(Person person, Role role, String action) {
        if (person == null || !person.hasRole(role)) {
            throw new BusinessRuleException("Only " + role.getDbValue().toLowerCase() + "s can " + action + ".");
        }
    }
}
