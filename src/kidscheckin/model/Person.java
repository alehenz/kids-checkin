package kidscheckin.model;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;
import kidscheckin.model.enums.Role;

/**
 * An adult in the system. One person can hold several roles (a parent who also
 * volunteers), so roles are a set rather than subclasses.
 */
public class Person {
    private int personId;
    private Integer householdId; // null for adults outside a registered household
    private String firstName;
    private String lastName;
    private LocalDate dob;
    private String email;
    private String phone;
    private final Set<Role> roles = EnumSet.noneOf(Role.class);
    private VolunteerProfile volunteerProfile; // null unless the person volunteers

    public Person(int personId, Integer householdId, String firstName, String lastName,
                  LocalDate dob, String email, String phone) {
        this.personId = personId;
        this.householdId = householdId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.dob = dob;
        this.email = email;
        this.phone = phone;
    }

    public boolean hasRole(Role role) {
        return roles.contains(role);
    }

    public void addRole(Role role) {
        roles.add(role);
    }

    /** True only for people with the Volunteer role and an approved clearance. */
    public boolean isApprovedVolunteer() {
        return hasRole(Role.VOLUNTEER) && volunteerProfile != null && volunteerProfile.isApproved();
    }

    public int getPersonId() { return personId; }
    public Integer getHouseholdId() { return householdId; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getFullName() { return firstName + " " + lastName; }
    public LocalDate getDob() { return dob; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public Set<Role> getRoles() { return roles; }
    public VolunteerProfile getVolunteerProfile() { return volunteerProfile; }
    public void setVolunteerProfile(VolunteerProfile profile) { this.volunteerProfile = profile; }

    // Soft delete: an inactive record is hidden from check-in and search, but its history is kept.
    private boolean active = true;
    private String deactivationReason;

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getDeactivationReason() { return deactivationReason; }
    public void setDeactivationReason(String reason) { this.deactivationReason = reason; }

    @Override
    public String toString() {
        return active ? getFullName() : getFullName() + " (inactive)";
    }
}
