package kidscheckin.dao.mysql;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.ChildDAO;
import kidscheckin.dao.DataAccessException;
import kidscheckin.model.Child;

public class MySqlChildDAO implements ChildDAO {

    private static final String COLUMNS =
            "child_id, household_id, fname, lname, dob, school, is_walking, "
          + "allergies, disability, care_notes, consent_given";

    @Override
    public List<Child> findByHousehold(int householdId) {
        String sql = "SELECT " + COLUMNS + " FROM child WHERE household_id = ? ORDER BY dob";
        List<Child> result = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, householdId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load children", e);
        }
    }

    @Override
    public Child findById(int childId) {
        String sql = "SELECT " + COLUMNS + " FROM child WHERE child_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, childId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load child " + childId, e);
        }
    }

    @Override
    public int insert(Child c, int enteredBy) {
        String sql = "INSERT INTO child (household_id, fname, lname, dob, school, is_walking, "
                   + "allergies, disability, care_notes, consent_given, entered_by) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, c.getHouseholdId());
            ps.setString(2, c.getFirstName());
            ps.setString(3, c.getLastName());
            ps.setDate(4, Date.valueOf(c.getDob()));
            ps.setString(5, c.getSchool());
            ps.setString(6, JdbcUtil.flag(c.isWalking()));
            ps.setString(7, c.getAllergies());
            ps.setString(8, c.getDisability());
            ps.setString(9, c.getCareNotes());
            ps.setString(10, JdbcUtil.flag(c.isConsentGiven()));
            ps.setInt(11, enteredBy);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save child", e);
        }
    }

    @Override
    public void update(Child c) {
        String sql = "UPDATE child SET fname = ?, lname = ?, dob = ?, school = ?, is_walking = ?, "
                   + "allergies = ?, disability = ?, care_notes = ? WHERE child_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, c.getFirstName());
            ps.setString(2, c.getLastName());
            ps.setDate(3, Date.valueOf(c.getDob()));
            ps.setString(4, c.getSchool());
            ps.setString(5, JdbcUtil.flag(c.isWalking()));
            ps.setString(6, c.getAllergies());
            ps.setString(7, c.getDisability());
            ps.setString(8, c.getCareNotes());
            ps.setInt(9, c.getChildId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update child", e);
        }
    }

    static Child map(ResultSet rs) throws SQLException {
        return new Child(
                rs.getInt("child_id"),
                rs.getInt("household_id"),
                rs.getString("fname"),
                rs.getString("lname"),
                JdbcUtil.toLocalDate(rs.getTimestamp("dob")),
                rs.getString("school"),
                JdbcUtil.yes(rs.getString("is_walking")),
                rs.getString("allergies"),
                rs.getString("disability"),
                rs.getString("care_notes"),
                JdbcUtil.yes(rs.getString("consent_given")));
    }
}
