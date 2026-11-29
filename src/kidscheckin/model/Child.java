package kidscheckin.model;

import java.time.LocalDate;
import java.time.Period;

public class Child {
    private int childId;
    private int householdId;
    private String firstName;
    private String lastName;
    private LocalDate dob;
    private String school;
    private boolean walking;
    private String allergies;
    private String disability;
    private String careNotes;
    private boolean consentGiven;

    public Child(int childId, int householdId, String firstName, String lastName, LocalDate dob,
                 String school, boolean walking, String allergies, String disability,
                 String careNotes, boolean consentGiven) {
        this.childId = childId;
        this.householdId = householdId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.dob = dob;
        this.school = school;
        this.walking = walking;
        this.allergies = allergies;
        this.disability = disability;
        this.careNotes = careNotes;
        this.consentGiven = consentGiven;
    }

    /** Age in completed years on a given date. Age is calculated, never stored. */
    public int getAgeOn(LocalDate date) {
        return Period.between(dob, date).getYears();
    }

    public boolean hasAllergies() {
        return allergies != null && !allergies.isBlank();
    }

    /** Disability or care notes exist. Shown to volunteers, only flagged on the tag. */
    public boolean hasCareAlert() {
        return (disability != null && !disability.isBlank())
                || (careNotes != null && !careNotes.isBlank());
    }

    public int getChildId() { return childId; }
    public int getHouseholdId() { return householdId; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getFullName() { return firstName + " " + lastName; }
    public LocalDate getDob() { return dob; }
    public String getSchool() { return school; }
    public boolean isWalking() { return walking; }
    public String getAllergies() { return allergies; }
    public String getDisability() { return disability; }
    public String getCareNotes() { return careNotes; }
    public boolean isConsentGiven() { return consentGiven; }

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
