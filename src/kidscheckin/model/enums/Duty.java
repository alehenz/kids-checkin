package kidscheckin.model.enums;

public enum Duty {
    ROOM("Room"),
    HALLWAY("Hallway"),
    COUNTER("Counter");

    private final String dbValue;

    Duty(String dbValue) {
        this.dbValue = dbValue;
    }

    /** Value stored in the database CHECK constraint. */
    public String getDbValue() {
        return dbValue;
    }

    public static Duty fromDb(String value) {
        for (Duty item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown Duty: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
