package kidscheckin.dao.oracle;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.EnterpriseDAO;
import kidscheckin.model.Enterprise;
import kidscheckin.model.Organization;
import kidscheckin.model.enums.EnterpriseType;
import kidscheckin.model.enums.OrganizationType;

public class OracleEnterpriseDAO implements EnterpriseDAO {

    @Override
    public Enterprise findByType(EnterpriseType type) {
        String sql = "SELECT enterprise_id, name, enterprise_type, police_org_code FROM enterprise "
                   + "WHERE enterprise_type = ? ORDER BY enterprise_id";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, type.getDbValue());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new Enterprise(rs.getInt("enterprise_id"), rs.getString("name"),
                        EnterpriseType.fromDb(rs.getString("enterprise_type")), rs.getString("police_org_code"));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load enterprise", e);
        }
    }

    @Override
    public void updatePoliceOrgCode(int enterpriseId, String code) {
        String sql = "UPDATE enterprise SET police_org_code = ? WHERE enterprise_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setInt(2, enterpriseId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save organization code", e);
        }
    }

    @Override
    public Organization findOrganization(OrganizationType type) {
        for (Organization o : findOrganizations()) {
            if (o.getType() == type) {
                return o;
            }
        }
        return null;
    }

    @Override
    public List<Organization> findOrganizations() {
        String sql = "SELECT org_id, enterprise_id, name, org_type FROM organization ORDER BY org_id";
        List<Organization> result = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Organization(rs.getInt("org_id"), rs.getInt("enterprise_id"),
                        rs.getString("name"), OrganizationType.fromDb(rs.getString("org_type"))));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load organizations", e);
        }
    }
}
