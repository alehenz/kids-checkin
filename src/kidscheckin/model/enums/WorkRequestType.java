package kidscheckin.model.enums;

public enum WorkRequestType {
    VOLUNTEER_APPLICATION("Volunteer Application"),
    POLICE_CHECK("Police Check"),
    DISCLOSURE("Disclosure"),
    INTERVIEW("Interview"),
    REMOVAL_REQUEST("Removal Request");

    private final String dbValue;

    WorkRequestType(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static WorkRequestType fromDb(String value) {
        if (value == null) {
            return null;
        }
        for (WorkRequestType item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown WorkRequestType: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
