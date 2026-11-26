package kidscheckin.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import kidscheckin.model.Person;
import kidscheckin.model.ReportTable;
import kidscheckin.model.Service;
import kidscheckin.model.enums.ClearanceStatus;
import kidscheckin.service.ReportService;
import kidscheckin.service.ScheduleService;
import kidscheckin.service.Session;
import kidscheckin.service.VolunteerAdminService;

public class AdminController {

    private final VolunteerAdminService volunteerAdminService;
    private final ScheduleService scheduleService;
    private final ReportService reportService;
    private final Session session;

    public AdminController(VolunteerAdminService volunteerAdminService, ScheduleService scheduleService,
                           ReportService reportService, Session session) {
        this.volunteerAdminService = volunteerAdminService;
        this.scheduleService = scheduleService;
        this.reportService = reportService;
        this.session = session;
    }

    private Person me() {
        return session.getCurrentUser();
    }

    // Volunteers
    public void onRegisterVolunteer(String first, String last, String email, String phone,
                                    String username, char[] password, char[] confirm) {
        volunteerAdminService.registerVolunteer(me(), first, last, email, phone, username,
                new String(password), new String(confirm));
    }

    public List<Person> onSearchAdults(String term) { return volunteerAdminService.searchAdults(me(), term); }
    public void onAddVolunteerRole(Person p) { volunteerAdminService.addVolunteerRole(me(), p); }
    public List<Person> loadVolunteers(ClearanceStatus s) { return volunteerAdminService.getVolunteers(me(), s); }
    public void onReview(Person v, boolean approve, LocalDate checkDate) { volunteerAdminService.review(me(), v, approve, checkDate); }
    public void onDeactivate(Person v) { volunteerAdminService.deactivate(me(), v); }

    // Services
    public List<Service> loadServices() { return scheduleService.getRecentAndUpcoming(); }
    public void onSchedule(String name, LocalDateTime start) { scheduleService.schedule(me(), name, start); }
    public void onOpen(Service s) { scheduleService.open(me(), s); }
    public void onClose(Service s) { scheduleService.close(me(), s); }

    // Reports
    public List<Service> loadReportServices() { return reportService.getServices(me()); }
    public ReportTable onRunReport(Service s, String report) { return reportService.run(me(), s, report); }
}
