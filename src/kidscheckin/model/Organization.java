package kidscheckin.model;

import kidscheckin.model.enums.OrganizationType;

/** A unit inside an enterprise that receives work requests (its work queue). */
public class Organization {
    private final int orgId;
    private final int enterpriseId;
    private final String name;
    private final OrganizationType type;

    public Organization(int orgId, int enterpriseId, String name, OrganizationType type) {
        this.orgId = orgId;
        this.enterpriseId = enterpriseId;
        this.name = name;
        this.type = type;
    }

    public int getOrgId() { return orgId; }
    public int getEnterpriseId() { return enterpriseId; }
    public String getName() { return name; }
    public OrganizationType getType() { return type; }

    @Override
    public String toString() {
        return name;
    }
}
