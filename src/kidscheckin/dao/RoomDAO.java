package kidscheckin.dao;

import java.util.List;
import kidscheckin.model.Room;

public interface RoomDAO {

    List<Room> findAll();

    Room findById(int roomId);
}
