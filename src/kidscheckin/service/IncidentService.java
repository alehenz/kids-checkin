package kidscheckin.service;

import java.time.LocalDateTime;
import java.util.List;
import kidscheckin.dao.AttendanceDAO;
import kidscheckin.dao.IncidentDAO;
import kidscheckin.model.Attendance;
import kidscheckin.model.Incident;
import kidscheckin.model.Person;
import kidscheckin.model.Room;
import kidscheckin.model.Service;
import kidscheckin.model.enums.IncidentType;
import kidscheckin.model.enums.Role;

/** Use case: Report incident. Also used by checkout when an override attempt fails. */
public class IncidentService {

    private final IncidentDAO incidentDAO;
    private final AttendanceDAO attendanceDAO;

    public IncidentService(IncidentDAO incidentDAO, AttendanceDAO attendanceDAO) {
        this.incidentDAO = incidentDAO;
        this.attendanceDAO = attendanceDAO;
    }

    public List<Attendance> getChildrenInService(Service service) {
        if (service == null) {
            throw new BusinessRuleException("Start your shift for a service first.");
        }
        return attendanceDAO.findCheckedInByService(service.getServiceId(), null);
    }

    /** Volunteer reports an incident from the UI. */
    public Incident report(Person reporter, Service service, Room room, Attendance child,
                           IncidentType type, String description) {
        if (reporter == null || !(reporter.isApprovedVolunteer() || reporter.hasRole(Role.ADMIN))) {
            throw new BusinessRuleException("Only approved volunteers and admins can report incidents.");
        }
        if (service == null) {
            throw new BusinessRuleException("Start your shift for a service first.");
        }
        if (type == null) {
            throw new BusinessRuleException("Select the incident type.");
        }
        String d = Validation.required(description, "Description");
        if (d.length() < 10) {
            throw new BusinessRuleException("Describe what happened in at least a full sentence.");
        }
        Integer roomId = room != null ? room.getRoomId() : (child != null ? child.getRoomId() : null);
        Integer childId = child != null ? child.getChildId() : null;
        return record(service.getServiceId(), roomId, childId, reporter.getPersonId(), type, d);
    }

    /** Records an incident directly. Runs in auto-commit so it survives a refused checkout. */
    Incident record(int serviceId, Integer roomId, Integer childId, int reporterId,
                    IncidentType type, String description) {
        Incident incident = new Incident(0, serviceId, roomId, childId, reporterId,
                type.getDbValue(), description, LocalDateTime.now());
        incidentDAO.insert(incident);
        return incident;
    }
}
