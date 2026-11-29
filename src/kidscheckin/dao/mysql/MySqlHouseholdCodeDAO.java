package kidscheckin.dao.mysql;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.HouseholdCodeDAO;
import kidscheckin.model.HouseholdCode;
import kidscheckin.model.enums.CodeStatus;

public class MySqlHouseholdCodeDAO implements HouseholdCodeDAO {

    private static final String COLUMNS = "code_id, household_id, service_id, code, status";

    @Override
    public HouseholdCode findByHouseholdAndService(int householdId, int serviceId) {
        String sql = "SELECT " + COLUMNS + " FROM household_code "
                   + "WHERE household_id = ? AND service_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, householdId);
            ps.setInt(2, serviceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load household code", e);
        }
    }

    @Override
    public HouseholdCode findByCode(int serviceId, String code) {
        String sql = "SELECT " + COLUMNS + " FROM household_code "
                   + "WHERE service_id = ? AND code = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, serviceId);
            ps.setString(2, code.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not look up code", e);
        }
    }

    @Override
    public HouseholdCode insert(int householdId, int serviceId, String code) {
        String sql = "INSERT INTO household_code (household_id, service_id, code, status) "
                   + "VALUES (?, ?, ?, ?)";
        // code_id is AUTO_INCREMENT; ask MySQL to return the generated value.
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, householdId);
            ps.setInt(2, serviceId);
            ps.setString(3, code);
            ps.setString(4, CodeStatus.ACTIVE.getDbValue());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new HouseholdCode(keys.getInt(1), householdId, serviceId, code, CodeStatus.ACTIVE);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not create household code", e);
        }
    }

    @Override
    public void updateStatus(int codeId, CodeStatus status) {
        String sql = "UPDATE household_code SET status = ? WHERE code_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, status.getDbValue());
            ps.setInt(2, codeId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update code " + codeId, e);
        }
    }

    @Override
    public int countSharedServices(int householdA, int householdB) {
        try {
            return JdbcUtil.count("SELECT COUNT(*) FROM household_code a JOIN household_code b "
                    + "ON a.service_id = b.service_id WHERE a.household_id = ? AND b.household_id = ?",
                    householdA, householdB);
        } catch (SQLException e) {
            throw new DataAccessException("Could not compare household codes", e);
        }
    }

    @Override
    public void moveToHousehold(int fromHouseholdId, int toHouseholdId) {
        try {
            JdbcUtil.execute("UPDATE household_code SET household_id = ? WHERE household_id = ?",
                    toHouseholdId, fromHouseholdId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not move household codes", e);
        }
    }

    private HouseholdCode map(ResultSet rs) throws SQLException {
        return new HouseholdCode(
                rs.getInt("code_id"),
                rs.getInt("household_id"),
                rs.getInt("service_id"),
                rs.getString("code"),
                CodeStatus.fromDb(rs.getString("status")));
    }
}
