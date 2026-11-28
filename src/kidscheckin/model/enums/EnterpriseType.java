package kidscheckin.model.enums;

public enum EnterpriseType {
    CHURCH("Church"),
    POLICE_SERVICE("Police Service");

    private final String dbValue;

    EnterpriseType(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static EnterpriseType fromDb(String value) {
        if (value == null) {
            return null;
        }
        for (EnterpriseType item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown EnterpriseType: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
