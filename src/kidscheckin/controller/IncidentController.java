package kidscheckin.controller;

import java.util.List;
import kidscheckin.model.Attendance;
import kidscheckin.model.Room;
import kidscheckin.model.enums.IncidentType;
import kidscheckin.service.IncidentService;
import kidscheckin.service.Session;
import kidscheckin.service.ShiftService;

public class IncidentController {

    private final IncidentService incidentService;
    private final ShiftService shiftService;
    private final Session session;

    public IncidentController(IncidentService incidentService, ShiftService shiftService, Session session) {
        this.incidentService = incidentService;
        this.shiftService = shiftService;
        this.session = session;
    }

    public List<Room> loadRooms() { return shiftService.getRooms(); }

    public List<Attendance> loadChildren() {
        return incidentService.getChildrenInService(session.getCurrentService());
    }

    public void onReport(Room room, Attendance child, IncidentType type, String description) {
        incidentService.report(session.getCurrentUser(), session.getCurrentService(), room, child, type, description);
    }
}
