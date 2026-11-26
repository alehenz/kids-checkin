package kidscheckin.model.enums;

public enum ServiceStatus {
    SCHEDULED("Scheduled"),
    OPEN("Open"),
    CLOSED("Closed");

    private final String dbValue;

    ServiceStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    /** Value stored in the database CHECK constraint. */
    public String getDbValue() {
        return dbValue;
    }

    public static ServiceStatus fromDb(String value) {
        for (ServiceStatus item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown ServiceStatus: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
