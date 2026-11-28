package kidscheckin.model.enums;

public enum CheckResult {
    CLEAR("Clear"),
    RECORD_FOUND("Record found");

    private final String dbValue;

    CheckResult(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static CheckResult fromDb(String value) {
        if (value == null) {
            return null;
        }
        for (CheckResult item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown CheckResult: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
