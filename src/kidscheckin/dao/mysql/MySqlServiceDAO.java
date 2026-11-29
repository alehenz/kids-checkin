package kidscheckin.dao.mysql;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.ServiceDAO;
import kidscheckin.model.Service;
import kidscheckin.model.enums.ServiceStatus;

public class MySqlServiceDAO implements ServiceDAO {

    @Override
    public List<Service> findOpen() {
        String sql = "SELECT service_id, name, start_datetime, status FROM service "
                   + "WHERE status = ? ORDER BY start_datetime";
        List<Service> result = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, ServiceStatus.OPEN.getDbValue());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load services", e);
        }
    }

    @Override
    public Service findById(int serviceId) {
        String sql = "SELECT service_id, name, start_datetime, status FROM service WHERE service_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, serviceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load service " + serviceId, e);
        }
    }

    @Override
    public List<Service> findFrom(LocalDateTime from) {
        String sql = "SELECT service_id, name, start_datetime, status FROM service "
                   + "WHERE start_datetime >= ? ORDER BY start_datetime";
        List<Service> result = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(from));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load services", e);
        }
    }

    @Override
    public int insert(String name, LocalDateTime start) {
        String sql = "INSERT INTO service (name, start_datetime, status) VALUES (?, ?, ?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setTimestamp(2, Timestamp.valueOf(start));
            ps.setString(3, ServiceStatus.SCHEDULED.getDbValue());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not schedule service", e);
        }
    }

    @Override
    public void updateStatus(int serviceId, ServiceStatus status) {
        String sql = "UPDATE service SET status = ? WHERE service_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, status.getDbValue());
            ps.setInt(2, serviceId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update service", e);
        }
    }

    private Service map(ResultSet rs) throws SQLException {
        return new Service(
                rs.getInt("service_id"),
                rs.getString("name"),
                JdbcUtil.toLocalDateTime(rs.getTimestamp("start_datetime")),
                ServiceStatus.fromDb(rs.getString("status")));
    }
}
