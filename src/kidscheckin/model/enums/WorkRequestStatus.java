package kidscheckin.model.enums;

public enum WorkRequestStatus {
    SUBMITTED("Submitted"),
    ACCEPTED("Accepted"),
    DECLINED("Declined"),
    ASSIGNED("Assigned"),
    COMPLETED("Completed"),
    RELEASED("Released"),
    DISCLOSED("Disclosed"),
    SCHEDULED("Scheduled"),
    CONFIRMED("Confirmed"),
    CANCELLED("Cancelled");

    private final String dbValue;

    WorkRequestStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static WorkRequestStatus fromDb(String value) {
        if (value == null) {
            return null;
        }
        for (WorkRequestStatus item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown WorkRequestStatus: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
