package kidscheckin.dao.mysql;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.AuthorizedPickupDAO;
import kidscheckin.dao.DataAccessException;
import kidscheckin.model.AuthorizedPickup;

public class MySqlAuthorizedPickupDAO implements AuthorizedPickupDAO {

    @Override
    public List<AuthorizedPickup> findByHousehold(int householdId) {
        String sql = "SELECT pickup_id, household_id, full_name, relationship, phone, is_restricted "
                   + "FROM authorized_pickup WHERE household_id = ? ORDER BY is_restricted, full_name";
        List<AuthorizedPickup> result = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, householdId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new AuthorizedPickup(
                            rs.getInt("pickup_id"),
                            rs.getInt("household_id"),
                            rs.getString("full_name"),
                            rs.getString("relationship"),
                            rs.getString("phone"),
                            JdbcUtil.yes(rs.getString("is_restricted"))));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load pickup list", e);
        }
    }

    @Override
    public int insert(AuthorizedPickup p) {
        String sql = "INSERT INTO authorized_pickup (household_id, full_name, relationship, phone, is_restricted) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getHouseholdId());
            ps.setString(2, p.getFullName());
            ps.setString(3, p.getRelationship());
            ps.setString(4, p.getPhone());
            ps.setString(5, JdbcUtil.flag(p.isRestricted()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save pickup person", e);
        }
    }

    @Override
    public void moveToHousehold(int fromHouseholdId, int toHouseholdId) {
        try {
            JdbcUtil.execute("UPDATE authorized_pickup SET household_id = ? WHERE household_id = ?",
                    toHouseholdId, fromHouseholdId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not move pickup list", e);
        }
    }

    @Override
    public void delete(int pickupId, int householdId) {
        // household_id in the WHERE clause stops one family deleting another family's entry.
        String sql = "DELETE FROM authorized_pickup WHERE pickup_id = ? AND household_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, pickupId);
            ps.setInt(2, householdId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not remove pickup person", e);
        }
    }
}
