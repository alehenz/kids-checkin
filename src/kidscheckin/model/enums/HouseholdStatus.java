package kidscheckin.model.enums;

public enum HouseholdStatus {
    ACTIVE("Active"),
    PENDING("Pending"),
    INACTIVE("Inactive"),
    MERGED("Merged");

    private final String dbValue;

    HouseholdStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    /** Value stored in the database CHECK constraint. */
    public String getDbValue() {
        return dbValue;
    }

    public static HouseholdStatus fromDb(String value) {
        for (HouseholdStatus item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown HouseholdStatus: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
