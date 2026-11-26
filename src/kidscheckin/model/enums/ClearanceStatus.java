package kidscheckin.model.enums;

public enum ClearanceStatus {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    INACTIVE("Inactive");

    private final String dbValue;

    ClearanceStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    /** Value stored in the database CHECK constraint. */
    public String getDbValue() {
        return dbValue;
    }

    public static ClearanceStatus fromDb(String value) {
        for (ClearanceStatus item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown ClearanceStatus: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
