package kidscheckin.service;

import java.time.LocalDateTime;
import java.util.List;
import kidscheckin.dao.ReportDAO;
import kidscheckin.dao.ServiceDAO;
import kidscheckin.model.Person;
import kidscheckin.model.ReportTable;
import kidscheckin.model.Service;
import kidscheckin.model.enums.Role;

/** Admin use case: Run reports. Read-only. */
public class ReportService {

    private final ReportDAO reportDAO;
    private final ServiceDAO serviceDAO;

    public ReportService(ReportDAO reportDAO, ServiceDAO serviceDAO) {
        this.reportDAO = reportDAO;
        this.serviceDAO = serviceDAO;
    }

    public List<Service> getServices(Person admin) {
        AuthService.requireRole(admin, Role.ADMIN, "run reports");
        return serviceDAO.findFrom(LocalDateTime.now().minusDays(90));
    }

    public ReportTable run(Person admin, Service service, String report) {
        AuthService.requireRole(admin, Role.ADMIN, "run reports");
        if (service == null) {
            throw new BusinessRuleException("Select a service.");
        }
        int id = service.getServiceId();
        switch (report) {
            case REPORT_ROOMS: return reportDAO.roomSummary(id);
            case REPORT_INCIDENTS: return reportDAO.incidents(id);
            case REPORT_OVERRIDES: return reportDAO.overrides(id);
            case REPORT_FIRST_TIME: return reportDAO.firstTimeChildren(id);
            case REPORT_VOLUNTEERS: return reportDAO.volunteersOnDuty(id);
            default: throw new BusinessRuleException("Unknown report.");
        }
    }

    public static final String REPORT_ROOMS = "Attendance by room";
    public static final String REPORT_INCIDENTS = "Incidents";
    public static final String REPORT_OVERRIDES = "No-code overrides";
    public static final String REPORT_FIRST_TIME = "First-time children";
    public static final String REPORT_VOLUNTEERS = "Volunteers on duty";

    public static final String[] REPORTS = {
        REPORT_ROOMS, REPORT_INCIDENTS, REPORT_OVERRIDES, REPORT_FIRST_TIME, REPORT_VOLUNTEERS
    };
}
