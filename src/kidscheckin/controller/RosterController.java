package kidscheckin.controller;

import java.util.List;
import kidscheckin.model.Attendance;
import kidscheckin.model.Room;
import kidscheckin.service.RosterService;
import kidscheckin.service.Session;
import kidscheckin.service.ShiftService;

public class RosterController {

    private final RosterService rosterService;
    private final ShiftService shiftService;
    private final Session session;

    public RosterController(RosterService rosterService, ShiftService shiftService, Session session) {
        this.rosterService = rosterService;
        this.shiftService = shiftService;
        this.session = session;
    }

    public List<Room> loadRooms() { return shiftService.getRooms(); }
    public Room getShiftRoom() { return session.getShiftRoom(); }

    public List<Attendance> loadChildren(Room room) {
        return rosterService.getChildren(session.getCurrentService(), room);
    }

    public List<String> loadVolunteers(Room room) {
        return rosterService.getVolunteers(session.getCurrentService(), room);
    }

    public boolean onUndo(Attendance attendance) {
        return rosterService.undoCheckIn(session.getCurrentUser(), session.getCurrentService(), attendance);
    }
}
