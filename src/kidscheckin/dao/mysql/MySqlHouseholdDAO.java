package kidscheckin.dao.mysql;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.HouseholdDAO;
import kidscheckin.model.Household;
import kidscheckin.model.enums.HouseholdStatus;

public class MySqlHouseholdDAO implements HouseholdDAO {

    @Override
    public List<Household> search(String term) {
        // Any ACTIVE family member's name finds the household. Inactive and merged families are hidden.
        return runSearch("SELECT DISTINCT h.household_id, h.household_name, h.address, h.status "
                   + "FROM household h "
                   + "LEFT JOIN person p ON p.household_id = h.household_id AND p.is_active = 'Y' "
                   + "LEFT JOIN child c ON c.household_id = h.household_id AND c.is_active = 'Y' "
                   + "WHERE h.status IN ('Active', 'Pending') AND (UPPER(h.household_name) LIKE ? "
                   + "   OR UPPER(p.fname) LIKE ? OR UPPER(p.lname) LIKE ? "
                   + "   OR UPPER(c.fname) LIKE ? OR UPPER(c.lname) LIKE ?) "
                   + "ORDER BY h.household_name, h.household_id", term);
    }

    @Override
    public List<Household> searchAll(String term) {
        return runSearch("SELECT DISTINCT h.household_id, h.household_name, h.address, h.status "
                   + "FROM household h "
                   + "LEFT JOIN person p ON p.household_id = h.household_id "
                   + "LEFT JOIN child c ON c.household_id = h.household_id "
                   + "WHERE UPPER(h.household_name) LIKE ? "
                   + "   OR UPPER(p.fname) LIKE ? OR UPPER(p.lname) LIKE ? "
                   + "   OR UPPER(c.fname) LIKE ? OR UPPER(c.lname) LIKE ? "
                   + "ORDER BY h.household_name, h.household_id", term);
    }

    private List<Household> runSearch(String sql, String term) {
        String pattern = term.trim().toUpperCase() + "%";
        List<Household> result = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) {
                ps.setString(i, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Household search failed", e);
        }
    }

    @Override
    public Household findById(int householdId) {
        String sql = "SELECT household_id, household_name, address, status "
                   + "FROM household WHERE household_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, householdId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load household " + householdId, e);
        }
    }

    @Override
    public void markMerged(int duplicateId, int keptId) {
        String sql = "UPDATE household SET status = 'Merged', merged_into = ? WHERE household_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, keptId);
            ps.setInt(2, duplicateId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not mark household as merged", e);
        }
    }

    @Override
    public int insert(String name, String address, HouseholdStatus status) {
        String sql = "INSERT INTO household (household_name, address, status) VALUES (?, ?, ?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, address);
            ps.setString(3, status.getDbValue());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save household", e);
        }
    }

    @Override
    public void update(int householdId, String name, String address) {
        String sql = "UPDATE household SET household_name = ?, address = ? WHERE household_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, address);
            ps.setInt(3, householdId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update household", e);
        }
    }

    @Override
    public void updateStatus(int householdId, HouseholdStatus status) {
        String sql = "UPDATE household SET status = ? WHERE household_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, status.getDbValue());
            ps.setInt(2, householdId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update household status", e);
        }
    }

    private Household map(ResultSet rs) throws SQLException {
        return new Household(
                rs.getInt("household_id"),
                rs.getString("household_name"),
                rs.getString("address"),
                HouseholdStatus.fromDb(rs.getString("status")));
    }
}
