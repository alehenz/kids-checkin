package kidscheckin.model.enums;

public enum OrganizationType {
    KIDS_MINISTRY("Kids Ministry"),
    PASTORAL_OFFICE("Pastoral Office"),
    RECORDS_CHECK_UNIT("Records Check Unit");

    private final String dbValue;

    OrganizationType(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static OrganizationType fromDb(String value) {
        for (OrganizationType t : values()) {
            if (t.dbValue.equals(value)) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown OrganizationType: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
