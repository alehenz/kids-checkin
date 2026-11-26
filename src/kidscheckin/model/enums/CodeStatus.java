package kidscheckin.model.enums;

public enum CodeStatus {
    ACTIVE("Active"),
    EXPIRED("Expired"),
    VOID("Void");

    private final String dbValue;

    CodeStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    /** Value stored in the database CHECK constraint. */
    public String getDbValue() {
        return dbValue;
    }

    public static CodeStatus fromDb(String value) {
        for (CodeStatus item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown CodeStatus: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
