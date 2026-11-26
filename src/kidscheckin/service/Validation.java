package kidscheckin.service;

import java.time.LocalDate;
import kidscheckin.model.Child;
import kidscheckin.model.ChildForm;

/**
 * Shared validation. toChild() is the "Enter child care info" use case that both
 * parent registration and counter registration «include», written once.
 */
final class Validation {

    private Validation() { }

    static String required(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new BusinessRuleException(label + " is required.");
        }
        return value.trim();
    }

    static String optional(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    static String phone(String value) {
        String p = required(value, "Phone");
        if (digits(p).length() < 10) {
            throw new BusinessRuleException("Phone must have at least 10 digits.");
        }
        return p;
    }

    static String digits(String value) {
        return value == null ? "" : value.replaceAll("[^0-9]", "");
    }

    static String email(String value) {
        String e = optional(value);
        if (e != null && !e.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BusinessRuleException("Email address is not valid.");
        }
        return e;
    }

    static void credentials(String username, String password, String confirm) {
        String u = required(username, "Username");
        if (!u.matches("[A-Za-z0-9._]{3,30}")) {
            throw new BusinessRuleException("Username must be 3 to 30 letters, digits, dots or underscores.");
        }
        if (password == null || password.length() < 8) {
            throw new BusinessRuleException("Password must be at least 8 characters.");
        }
        if (!password.equals(confirm)) {
            throw new BusinessRuleException("Passwords do not match.");
        }
    }

    /** Normalizes a name for comparison: trimmed, single spaces, upper case. */
    static String nameKey(String name) {
        return name == null ? "" : name.trim().replaceAll("\\s+", " ").toUpperCase();
    }

    /** Validates a child form and builds the Child to save. */
    static Child toChild(int childId, int householdId, ChildForm f, boolean consent) {
        if (!consent) {
            throw new BusinessRuleException("The parent must consent to storing the child's care information.");
        }
        String first = required(f.firstName, "Child first name");
        String last = required(f.lastName, "Child last name");
        if (f.dob == null) {
            throw new BusinessRuleException("Date of birth is required for " + first + ".");
        }
        if (f.dob.isAfter(LocalDate.now())) {
            throw new BusinessRuleException("Date of birth for " + first + " is in the future.");
        }
        return new Child(childId, householdId, first, last, f.dob, optional(f.school), f.walking,
                optional(f.allergies), optional(f.disability), optional(f.careNotes), true);
    }
}
