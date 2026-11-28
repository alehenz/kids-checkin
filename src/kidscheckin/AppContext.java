package kidscheckin;

import kidscheckin.controller.AdminController;
import kidscheckin.controller.CheckInController;
import kidscheckin.controller.CheckOutController;
import kidscheckin.controller.FamilyController;
import kidscheckin.controller.IncidentController;
import kidscheckin.controller.LoginController;
import kidscheckin.controller.OnboardingController;
import kidscheckin.controller.PoliceController;
import kidscheckin.controller.RegistrationController;
import kidscheckin.controller.RosterController;
import kidscheckin.controller.ShiftController;
import kidscheckin.dao.AttendanceDAO;
import kidscheckin.dao.AuthorizedPickupDAO;
import kidscheckin.dao.ChildDAO;
import kidscheckin.dao.EnterpriseDAO;
import kidscheckin.dao.HouseholdCodeDAO;
import kidscheckin.dao.HouseholdDAO;
import kidscheckin.dao.IncidentDAO;
import kidscheckin.dao.PersonDAO;
import kidscheckin.dao.ReportDAO;
import kidscheckin.dao.RoomDAO;
import kidscheckin.dao.ServiceDAO;
import kidscheckin.dao.VolunteerAttendanceDAO;
import kidscheckin.dao.WorkRequestDAO;
import kidscheckin.dao.oracle.OracleAttendanceDAO;
import kidscheckin.dao.oracle.OracleAuthorizedPickupDAO;
import kidscheckin.dao.oracle.OracleChildDAO;
import kidscheckin.dao.oracle.OracleEnterpriseDAO;
import kidscheckin.dao.oracle.OracleHouseholdCodeDAO;
import kidscheckin.dao.oracle.OracleHouseholdDAO;
import kidscheckin.dao.oracle.OracleIncidentDAO;
import kidscheckin.dao.oracle.OraclePersonDAO;
import kidscheckin.dao.oracle.OracleReportDAO;
import kidscheckin.dao.oracle.OracleRoomDAO;
import kidscheckin.dao.oracle.OracleServiceDAO;
import kidscheckin.dao.oracle.OracleVolunteerAttendanceDAO;
import kidscheckin.dao.oracle.OracleWorkRequestDAO;
import kidscheckin.printing.ConsoleTagPrinter;
import kidscheckin.printing.TagPrinter;
import kidscheckin.service.AuthService;
import kidscheckin.service.CheckInService;
import kidscheckin.service.CheckOutService;
import kidscheckin.service.FamilyService;
import kidscheckin.service.IncidentService;
import kidscheckin.service.OnboardingService;
import kidscheckin.service.PoliceRecordsService;
import kidscheckin.service.RegistrationService;
import kidscheckin.service.ReportService;
import kidscheckin.service.RosterService;
import kidscheckin.service.ScheduleService;
import kidscheckin.service.Session;
import kidscheckin.service.ShiftService;
import kidscheckin.service.VolunteerAdminService;

/**
 * Composition root: the ONLY class that knows which implementations are used.
 * Swap OracleXxxDAO for a fake, or ConsoleTagPrinter for a real printer, here and
 * nowhere else. This is dependency injection done by hand.
 */
public class AppContext {

    private final Session session = new Session();
    private final LoginController loginController;
    private final RegistrationController registrationController;
    private final ShiftController shiftController;
    private final CheckInController checkInController;
    private final CheckOutController checkOutController;
    private final RosterController rosterController;
    private final IncidentController incidentController;
    private final FamilyController familyController;
    private final AdminController adminController;
    private final OnboardingController onboardingController;
    private final PoliceController policeController;

    public AppContext() {
        // Data access layer
        PersonDAO personDAO = new OraclePersonDAO();
        HouseholdDAO householdDAO = new OracleHouseholdDAO();
        ChildDAO childDAO = new OracleChildDAO();
        RoomDAO roomDAO = new OracleRoomDAO();
        ServiceDAO serviceDAO = new OracleServiceDAO();
        HouseholdCodeDAO codeDAO = new OracleHouseholdCodeDAO();
        AttendanceDAO attendanceDAO = new OracleAttendanceDAO();
        VolunteerAttendanceDAO volunteerAttendanceDAO = new OracleVolunteerAttendanceDAO();
        AuthorizedPickupDAO pickupDAO = new OracleAuthorizedPickupDAO();
        IncidentDAO incidentDAO = new OracleIncidentDAO();
        ReportDAO reportDAO = new OracleReportDAO();
        EnterpriseDAO enterpriseDAO = new OracleEnterpriseDAO();
        WorkRequestDAO workRequestDAO = new OracleWorkRequestDAO();
        TagPrinter printer = new ConsoleTagPrinter();

        // Service layer (business rules)
        AuthService authService = new AuthService(personDAO);
        RegistrationService registrationService = new RegistrationService(householdDAO, personDAO, childDAO);
        ShiftService shiftService = new ShiftService(volunteerAttendanceDAO, serviceDAO, roomDAO);
        CheckInService checkInService = new CheckInService(householdDAO, childDAO, roomDAO,
                codeDAO, attendanceDAO, printer);
        IncidentService incidentService = new IncidentService(incidentDAO, attendanceDAO);
        CheckOutService checkOutService = new CheckOutService(codeDAO, attendanceDAO, personDAO,
                pickupDAO, incidentService, authService);
        RosterService rosterService = new RosterService(attendanceDAO, volunteerAttendanceDAO, codeDAO);
        FamilyService familyService = new FamilyService(householdDAO, personDAO, childDAO, pickupDAO, reportDAO);
        OnboardingService onboardingService = new OnboardingService(workRequestDAO, enterpriseDAO, personDAO);
        PoliceRecordsService policeRecordsService = new PoliceRecordsService(workRequestDAO, personDAO, onboardingService);
        VolunteerAdminService volunteerAdminService = new VolunteerAdminService(personDAO, onboardingService);
        ScheduleService scheduleService = new ScheduleService(serviceDAO, attendanceDAO);
        ReportService reportService = new ReportService(reportDAO, serviceDAO);

        // Controllers
        loginController = new LoginController(authService, session);
        registrationController = new RegistrationController(registrationService);
        shiftController = new ShiftController(shiftService, session);
        checkInController = new CheckInController(checkInService, registrationService, session);
        checkOutController = new CheckOutController(checkOutService, checkInService, session);
        rosterController = new RosterController(rosterService, shiftService, session);
        incidentController = new IncidentController(incidentService, shiftService, session);
        familyController = new FamilyController(familyService, session);
        adminController = new AdminController(volunteerAdminService, scheduleService, reportService, session);
        onboardingController = new OnboardingController(onboardingService, session);
        policeController = new PoliceController(policeRecordsService, session);
    }

    public Session getSession() { return session; }
    public LoginController getLoginController() { return loginController; }
    public RegistrationController getRegistrationController() { return registrationController; }
    public ShiftController getShiftController() { return shiftController; }
    public CheckInController getCheckInController() { return checkInController; }
    public CheckOutController getCheckOutController() { return checkOutController; }
    public RosterController getRosterController() { return rosterController; }
    public IncidentController getIncidentController() { return incidentController; }
    public FamilyController getFamilyController() { return familyController; }
    public AdminController getAdminController() { return adminController; }
    public OnboardingController getOnboardingController() { return onboardingController; }
    public PoliceController getPoliceController() { return policeController; }
}
