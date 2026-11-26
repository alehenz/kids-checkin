package kidscheckin.model.enums;

public enum IncidentType {
    INJURY("Injury"),
    ALLERGIC_REACTION("Allergic reaction"),
    BEHAVIOR("Behavior"),
    UNAUTHORIZED_PICKUP("Unauthorized pickup attempt"),
    CODE_MISMATCH("Code mismatch"),
    OTHER("Other");

    private final String dbValue;

    IncidentType(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
