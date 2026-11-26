package kidscheckin.service;

import java.time.LocalDateTime;
import java.util.List;
import kidscheckin.dao.AttendanceDAO;
import kidscheckin.dao.ServiceDAO;
import kidscheckin.model.Person;
import kidscheckin.model.Service;
import kidscheckin.model.enums.Role;
import kidscheckin.model.enums.ServiceStatus;

/** Admin use case: Schedule service, plus opening and closing it. Scheduled -> Open -> Closed. */
public class ScheduleService {

    private final ServiceDAO serviceDAO;
    private final AttendanceDAO attendanceDAO;

    public ScheduleService(ServiceDAO serviceDAO, AttendanceDAO attendanceDAO) {
        this.serviceDAO = serviceDAO;
        this.attendanceDAO = attendanceDAO;
    }

    /** Services from the last 7 days onward, so recent ones can still be closed. */
    public List<Service> getRecentAndUpcoming() {
        return serviceDAO.findFrom(LocalDateTime.now().minusDays(7).toLocalDate().atStartOfDay());
    }

    public void schedule(Person admin, String name, LocalDateTime start) {
        AuthService.requireRole(admin, Role.ADMIN, "schedule services");
        String n = Validation.required(name, "Service name");
        if (start == null) {
            throw new BusinessRuleException("Enter the service date and time.");
        }
        if (start.isBefore(LocalDateTime.now().minusHours(1))) {
            throw new BusinessRuleException("A service cannot be scheduled in the past.");
        }
        serviceDAO.insert(n, start);
    }

    public void open(Person admin, Service service) {
        AuthService.requireRole(admin, Role.ADMIN, "open services");
        if (service == null || service.getStatus() != ServiceStatus.SCHEDULED) {
            throw new BusinessRuleException("Only a Scheduled service can be opened.");
        }
        serviceDAO.updateStatus(service.getServiceId(), ServiceStatus.OPEN);
    }

    public void close(Person admin, Service service) {
        AuthService.requireRole(admin, Role.ADMIN, "close services");
        if (service == null || service.getStatus() != ServiceStatus.OPEN) {
            throw new BusinessRuleException("Only an Open service can be closed.");
        }
        int stillIn = attendanceDAO.countCheckedInByService(service.getServiceId());
        if (stillIn > 0) {
            // A child-safety system must never "lose" a child by closing the service around them.
            throw new BusinessRuleException(stillIn + " child(ren) are still checked in. "
                    + "Check them out (or undo mistaken check-ins) before closing.");
        }
        serviceDAO.updateStatus(service.getServiceId(), ServiceStatus.CLOSED);
    }
}
