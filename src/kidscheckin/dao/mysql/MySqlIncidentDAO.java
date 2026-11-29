package kidscheckin.dao.mysql;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.IncidentDAO;
import kidscheckin.model.Incident;

public class MySqlIncidentDAO implements IncidentDAO {

    @Override
    public void insert(Incident i) {
        String sql = "INSERT INTO incident (service_id, room_id, child_id, reported_by, type, description, reported_at) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, i.getServiceId());
            JdbcUtil.setNullableInt(ps, 2, i.getRoomId());
            JdbcUtil.setNullableInt(ps, 3, i.getChildId());
            ps.setInt(4, i.getReportedBy());
            ps.setString(5, i.getType());
            ps.setString(6, i.getDescription());
            ps.setTimestamp(7, Timestamp.valueOf(i.getReportedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                i.setIncidentId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save incident", e);
        }
    }
}
