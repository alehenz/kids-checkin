package kidscheckin.controller;

import java.util.List;
import kidscheckin.model.Room;
import kidscheckin.model.Service;
import kidscheckin.model.VolunteerAttendance;
import kidscheckin.model.enums.Duty;
import kidscheckin.service.Session;
import kidscheckin.service.ShiftService;

public class ShiftController {

    private final ShiftService shiftService;
    private final Session session;

    public ShiftController(ShiftService shiftService, Session session) {
        this.shiftService = shiftService;
        this.session = session;
    }

    public List<Service> loadOpenServices() {
        return shiftService.getOpenServices();
    }

    public List<Room> loadRooms() {
        return shiftService.getRooms();
    }

    public VolunteerAttendance startShift(Service service, Duty duty, Room room) {
        VolunteerAttendance shift = shiftService.startShift(session.getCurrentUser(), service, duty, room);
        // If an earlier shift existed, use its room, not whatever is selected now.
        Room shiftRoom = shiftService.findRoom(shift.getRoomId());
        session.startShift(service, shift, shiftRoom);
        return shift;
    }

    public Session getSession() {
        return session;
    }
}
