package kidscheckin.dao.mysql;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.AttendanceDAO;
import kidscheckin.dao.DataAccessException;
import kidscheckin.model.Attendance;
import kidscheckin.model.enums.AttendanceStatus;

public class MySqlAttendanceDAO implements AttendanceDAO {

    private static final String CHECKED_IN = AttendanceStatus.CHECKED_IN.getDbValue();

    /** Attendance columns plus the CHILD columns MySqlChildDAO.map expects. */
    private static final String SELECT_WITH_CHILD =
            "SELECT a.attendance_id, a.child_id, a.room_id, a.code_id, a.checkin_time, "
          + "a.checkin_volunteer_id, a.checkout_time, a.checkout_volunteer_id, a.status, "
          + "a.override_flag, a.override_approver_id, a.room_override_reason, "
          + "a.released_to, a.override_note, a.cancelled_by, a.cancelled_at, "
          + "c.household_id, c.fname, c.lname, c.dob, c.school, c.is_walking, "
          + "c.allergies, c.disability, c.care_notes, c.consent_given, c.is_active, c.deactivation_reason, "
          + "r.name AS room_name "
          + "FROM attendance a "
          + "JOIN child c ON c.child_id = a.child_id "
          + "JOIN room r ON r.room_id = a.room_id ";

    @Override
    public void insert(Attendance a) {
        String sql = "INSERT INTO attendance (child_id, room_id, code_id, checkin_time, "
                   + "checkin_volunteer_id, status, override_flag, room_override_reason) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, a.getChildId());
            ps.setInt(2, a.getRoomId());
            ps.setInt(3, a.getCodeId());
            ps.setTimestamp(4, Timestamp.valueOf(a.getCheckinTime()));
            ps.setInt(5, a.getCheckinVolunteerId());
            ps.setString(6, a.getStatus().getDbValue());
            ps.setString(7, JdbcUtil.flag(a.isOverride()));
            ps.setString(8, a.getRoomOverrideReason());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                a.setAttendanceId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save check-in", e);
        }
    }

    @Override
    public boolean isChildCheckedIn(int childId, int serviceId) {
        // service_id is not in ATTENDANCE (it was redundant), so the service comes through the code.
        String sql = "SELECT COUNT(*) FROM attendance a "
                   + "JOIN household_code hc ON hc.code_id = a.code_id "
                   + "WHERE a.child_id = ? AND hc.service_id = ? AND a.status = ?";
        return count(sql, childId, serviceId) > 0;
    }

    @Override
    public int countCheckedInRoom(int roomId, int serviceId) {
        String sql = "SELECT COUNT(*) FROM attendance a "
                   + "JOIN household_code hc ON hc.code_id = a.code_id "
                   + "WHERE a.room_id = ? AND hc.service_id = ? AND a.status = ?";
        return count(sql, roomId, serviceId);
    }

    @Override
    public int countCheckedInByService(int serviceId) {
        String sql = "SELECT COUNT(*) FROM attendance a "
                   + "JOIN household_code hc ON hc.code_id = a.code_id "
                   + "WHERE hc.service_id = ? AND a.status = ?";
        return count(sql, serviceId);
    }

    @Override
    public int countCheckedInByCode(int codeId) {
        return count("SELECT COUNT(*) FROM attendance a WHERE a.code_id = ? AND a.status = ?", codeId);
    }

    @Override
    public List<Attendance> findCheckedInByCodeAndRoom(int codeId, int roomId) {
        String sql = SELECT_WITH_CHILD
                   + "WHERE a.code_id = ? AND a.room_id = ? AND a.status = ? ORDER BY c.fname";
        return list(sql, codeId, roomId);
    }

    @Override
    public List<Attendance> findCheckedInByCode(int codeId) {
        String sql = SELECT_WITH_CHILD + "WHERE a.code_id = ? AND a.status = ? ORDER BY r.min_age, c.fname";
        return list(sql, codeId);
    }

    @Override
    public List<Attendance> findCheckedInByHouseholdAndRoom(int householdId, int serviceId, int roomId) {
        String sql = SELECT_WITH_CHILD
                   + "JOIN household_code hc ON hc.code_id = a.code_id "
                   + "WHERE hc.household_id = ? AND hc.service_id = ? AND a.room_id = ? AND a.status = ? "
                   + "ORDER BY c.fname";
        return list(sql, householdId, serviceId, roomId);
    }

    @Override
    public List<Attendance> findCheckedInByService(int serviceId, Integer roomId) {
        if (roomId == null) {
            String sql = SELECT_WITH_CHILD
                       + "JOIN household_code hc ON hc.code_id = a.code_id "
                       + "WHERE hc.service_id = ? AND a.status = ? ORDER BY r.min_age, c.fname";
            return list(sql, serviceId);
        }
        String sql = SELECT_WITH_CHILD
                   + "JOIN household_code hc ON hc.code_id = a.code_id "
                   + "WHERE hc.service_id = ? AND a.room_id = ? AND a.status = ? ORDER BY c.fname";
        return list(sql, serviceId, roomId);
    }

    @Override
    public List<String> findRoomNamesWithCheckedInChildren(int codeId) {
        String sql = "SELECT DISTINCT r.name FROM attendance a "
                   + "JOIN room r ON r.room_id = a.room_id "
                   + "WHERE a.code_id = ? AND a.status = ?";
        List<String> result = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, codeId);
            ps.setString(2, CHECKED_IN);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(rs.getString(1));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load rooms for code", e);
        }
    }

    @Override
    public boolean checkOut(int attendanceId, int volunteerId) {
        // The status condition makes this safe against double checkout.
        String sql = "UPDATE attendance SET status = ?, checkout_time = NOW(), "
                   + "checkout_volunteer_id = ? WHERE attendance_id = ? AND status = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, AttendanceStatus.CHECKED_OUT.getDbValue());
            ps.setInt(2, volunteerId);
            ps.setInt(3, attendanceId);
            ps.setString(4, CHECKED_IN);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not check out " + attendanceId, e);
        }
    }

    @Override
    public boolean overrideCheckOut(int attendanceId, int volunteerId, int approverId,
                                    String releasedTo, String note) {
        String sql = "UPDATE attendance SET status = ?, checkout_time = NOW(), checkout_volunteer_id = ?, "
                   + "override_flag = 'Y', override_approver_id = ?, released_to = ?, override_note = ? "
                   + "WHERE attendance_id = ? AND status = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, AttendanceStatus.CHECKED_OUT.getDbValue());
            ps.setInt(2, volunteerId);
            ps.setInt(3, approverId);
            ps.setString(4, releasedTo);
            ps.setString(5, note);
            ps.setInt(6, attendanceId);
            ps.setString(7, CHECKED_IN);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not record override checkout " + attendanceId, e);
        }
    }

    @Override
    public boolean cancel(int attendanceId, int cancelledBy) {
        String sql = "UPDATE attendance SET status = ?, cancelled_by = ?, cancelled_at = NOW() "
                   + "WHERE attendance_id = ? AND status = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, AttendanceStatus.CANCELLED.getDbValue());
            ps.setInt(2, cancelledBy);
            ps.setInt(3, attendanceId);
            ps.setString(4, CHECKED_IN);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not undo check-in " + attendanceId, e);
        }
    }

    /** COUNT(*) query whose last parameter is the Checked In status. */
    private int count(String sql, int... ids) {
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            int i = 1;
            for (int id : ids) {
                ps.setInt(i++, id);
            }
            ps.setString(i, CHECKED_IN);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not count attendance", e);
        }
    }

    /** List query whose last parameter is the Checked In status. */
    private List<Attendance> list(String sql, int... ids) {
        List<Attendance> result = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            int i = 1;
            for (int id : ids) {
                ps.setInt(i++, id);
            }
            ps.setString(i, CHECKED_IN);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Attendance a = map(rs);
                    a.setChild(MySqlChildDAO.map(rs));
                    a.setRoomName(rs.getString("room_name"));
                    result.add(a);
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load attendance", e);
        }
    }

    private Attendance map(ResultSet rs) throws SQLException {
        Attendance a = new Attendance(
                rs.getInt("attendance_id"),
                rs.getInt("child_id"),
                rs.getInt("room_id"),
                rs.getInt("code_id"),
                JdbcUtil.toLocalDateTime(rs.getTimestamp("checkin_time")),
                rs.getInt("checkin_volunteer_id"),
                JdbcUtil.toLocalDateTime(rs.getTimestamp("checkout_time")),
                JdbcUtil.getInteger(rs, "checkout_volunteer_id"),
                AttendanceStatus.fromDb(rs.getString("status")),
                JdbcUtil.yes(rs.getString("override_flag")),
                JdbcUtil.getInteger(rs, "override_approver_id"),
                rs.getString("room_override_reason"));
        a.setReleasedTo(rs.getString("released_to"));
        a.setOverrideNote(rs.getString("override_note"));
        a.setCancelledBy(JdbcUtil.getInteger(rs, "cancelled_by"));
        a.setCancelledAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("cancelled_at")));
        return a;
    }
}
