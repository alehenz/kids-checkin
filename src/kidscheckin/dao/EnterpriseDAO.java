package kidscheckin.dao;

import java.util.List;
import kidscheckin.model.Enterprise;
import kidscheckin.model.Organization;
import kidscheckin.model.enums.EnterpriseType;
import kidscheckin.model.enums.OrganizationType;

public interface EnterpriseDAO {

    Enterprise findByType(EnterpriseType type);

    void updatePoliceOrgCode(int enterpriseId, String code);

    Organization findOrganization(OrganizationType type);

    List<Organization> findOrganizations();
}
