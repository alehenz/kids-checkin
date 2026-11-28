package kidscheckin.model;

import kidscheckin.model.enums.EnterpriseType;

/** Top of the ecosystem hierarchy: the church, or the police service. */
public class Enterprise {
    private final int enterpriseId;
    private final String name;
    private final EnterpriseType type;
    private final String policeOrgCode; // church only

    public Enterprise(int enterpriseId, String name, EnterpriseType type, String policeOrgCode) {
        this.enterpriseId = enterpriseId;
        this.name = name;
        this.type = type;
        this.policeOrgCode = policeOrgCode;
    }

    public int getEnterpriseId() { return enterpriseId; }
    public String getName() { return name; }
    public EnterpriseType getType() { return type; }
    public String getPoliceOrgCode() { return policeOrgCode; }

    @Override
    public String toString() {
        return name;
    }
}
