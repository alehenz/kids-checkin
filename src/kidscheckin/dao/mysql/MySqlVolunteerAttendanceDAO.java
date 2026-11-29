package kidscheckin.dao.mysql;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.VolunteerAttendanceDAO;
import kidscheckin.model.VolunteerAttendance;
import kidscheckin.model.enums.Duty;

public class MySqlVolunteerAttendanceDAO implements VolunteerAttendanceDAO {

    @Override
    public void insert(VolunteerAttendance v) {
        String sql = "INSERT INTO volunteer_attendance (service_id, person_id, room_id, duty, checkin_time) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, v.getServiceId());
            ps.setInt(2, v.getPersonId());
            JdbcUtil.setNullableInt(ps, 3, v.getRoomId());
            ps.setString(4, v.getDuty().getDbValue());
            ps.setTimestamp(5, Timestamp.valueOf(v.getCheckinTime()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                v.setVolAttId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save volunteer check-in", e);
        }
    }

    @Override
    public VolunteerAttendance findShift(int personId, int serviceId) {
        String sql = "SELECT vol_att_id, service_id, person_id, room_id, duty, checkin_time "
                   + "FROM volunteer_attendance WHERE person_id = ? AND service_id = ? "
                   + "ORDER BY checkin_time DESC";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, personId);
            ps.setInt(2, serviceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new VolunteerAttendance(
                        rs.getInt("vol_att_id"),
                        rs.getInt("service_id"),
                        rs.getInt("person_id"),
                        JdbcUtil.getInteger(rs, "room_id"),
                        Duty.fromDb(rs.getString("duty")),
                        JdbcUtil.toLocalDateTime(rs.getTimestamp("checkin_time")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load volunteer shift", e);
        }
    }

    @Override
    public List<String> findVolunteerNames(int serviceId, Integer roomId) {
        String sql = "SELECT CONCAT(p.fname, ' ', p.lname, ' (', va.duty, ')') "
                   + "FROM volunteer_attendance va JOIN person p ON p.person_id = va.person_id "
                   + "WHERE va.service_id = ? AND "
                   + (roomId == null ? "va.room_id IS NULL " : "va.room_id = ? ")
                   + "ORDER BY p.fname";
        List<String> result = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, serviceId);
            if (roomId != null) {
                ps.setInt(2, roomId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(rs.getString(1));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load volunteers on duty", e);
        }
    }
}
