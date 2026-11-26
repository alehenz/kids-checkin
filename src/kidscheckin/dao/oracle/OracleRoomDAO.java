package kidscheckin.dao.oracle;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.RoomDAO;
import kidscheckin.model.Room;

public class OracleRoomDAO implements RoomDAO {

    @Override
    public List<Room> findAll() {
        String sql = "SELECT room_id, name, capacity, min_age, max_age FROM room ORDER BY min_age";
        List<Room> result = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load rooms", e);
        }
    }

    @Override
    public Room findById(int roomId) {
        String sql = "SELECT room_id, name, capacity, min_age, max_age FROM room WHERE room_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load room " + roomId, e);
        }
    }

    private Room map(ResultSet rs) throws SQLException {
        return new Room(
                rs.getInt("room_id"),
                rs.getString("name"),
                rs.getInt("capacity"),
                rs.getInt("min_age"),
                rs.getInt("max_age"));
    }
}
