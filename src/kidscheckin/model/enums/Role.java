package kidscheckin.model.enums;

public enum Role {
    GUARDIAN("Guardian"),
    VOLUNTEER("Volunteer"),
    ADMIN("Admin");

    private final String dbValue;

    Role(String dbValue) {
        this.dbValue = dbValue;
    }

    /** Value stored in the database CHECK constraint. */
    public String getDbValue() {
        return dbValue;
    }

    public static Role fromDb(String value) {
        for (Role item : values()) {
            if (item.dbValue.equals(value)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown Role: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
