package kidscheckin.model;

public class AuthorizedPickup {
    private int pickupId;
    private int householdId;
    private String fullName;
    private String relationship;
    private String phone;
    private boolean restricted; // true = "do not release to" this person

    public AuthorizedPickup(int pickupId, int householdId, String fullName,
                            String relationship, String phone, boolean restricted) {
        this.pickupId = pickupId;
        this.householdId = householdId;
        this.fullName = fullName;
        this.relationship = relationship;
        this.phone = phone;
        this.restricted = restricted;
    }

    public int getPickupId() { return pickupId; }
    public int getHouseholdId() { return householdId; }
    public String getFullName() { return fullName; }
    public String getRelationship() { return relationship; }
    public String getPhone() { return phone; }
    public boolean isRestricted() { return restricted; }
}
