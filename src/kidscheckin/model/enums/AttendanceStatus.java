package kidscheckin.model.enums;

public enum AttendanceStatus {
    CHECKED_IN("Checked In"),
    CHECKED_OUT("Checked Out"),
    CANCELLED("Cancelled");

    private final String dbValue;

    AttendanceStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    /** Value stored in the database CHECK constraint. */
    public String getDbValue() {
        return dbValue;
    }

    public static AttendanceStatus fromDb(String value) {
        for (AttendanceStatus item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown AttendanceStatus: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
