package kidscheckin.model.enums;

public enum InterviewOutcome {
    PASSED("Passed"),
    NOT_PASSED("Not passed");

    private final String dbValue;

    InterviewOutcome(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static InterviewOutcome fromDb(String value) {
        if (value == null) {
            return null;
        }
        for (InterviewOutcome item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown InterviewOutcome: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
