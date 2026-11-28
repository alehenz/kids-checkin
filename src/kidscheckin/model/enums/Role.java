package kidscheckin.model.enums;

/** Each role belongs to one organization, which places it in the ecosystem hierarchy. */
public enum Role {
    GUARDIAN("Guardian", OrganizationType.KIDS_MINISTRY),
    VOLUNTEER("Volunteer", OrganizationType.KIDS_MINISTRY),
    ADMIN("Admin", OrganizationType.PASTORAL_OFFICE),
    POLICE_CLERK("Police Clerk", OrganizationType.RECORDS_CHECK_UNIT),
    POLICE_SUPERVISOR("Police Supervisor", OrganizationType.RECORDS_CHECK_UNIT);

    private final String dbValue;
    private final OrganizationType organizationType;

    Role(String dbValue, OrganizationType organizationType) {
        this.dbValue = dbValue;
        this.organizationType = organizationType;
    }

    public String getDbValue() {
        return dbValue;
    }

    public OrganizationType getOrganizationType() {
        return organizationType;
    }

    public static Role fromDb(String value) {
        for (Role r : values()) {
            if (r.dbValue.equals(value)) {
                return r;
            }
        }
        throw new IllegalArgumentException("Unknown Role: " + value);
    }

    @Override
    public String toString() {
        return dbValue;
    }
}
