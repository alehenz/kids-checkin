package kidscheckin.service;

import java.sql.SQLException;
import java.util.List;
import kidscheckin.dao.AttendanceDAO;
import kidscheckin.dao.HouseholdCodeDAO;
import kidscheckin.dao.VolunteerAttendanceDAO;
import kidscheckin.db.DatabaseConnection;
import kidscheckin.model.Attendance;
import kidscheckin.model.Person;
import kidscheckin.model.Room;
import kidscheckin.model.Service;
import kidscheckin.model.enums.CodeStatus;
import kidscheckin.model.enums.Role;

/** Use cases: View room roster and Undo check-in. */
public class RosterService {

    /** Child-protection policy: never one adult alone with children. */
    public static final int MIN_ADULTS_PER_ROOM = 2;

    private final AttendanceDAO attendanceDAO;
    private final VolunteerAttendanceDAO volunteerAttendanceDAO;
    private final HouseholdCodeDAO codeDAO;

    public RosterService(AttendanceDAO attendanceDAO, VolunteerAttendanceDAO volunteerAttendanceDAO,
                         HouseholdCodeDAO codeDAO) {
        this.attendanceDAO = attendanceDAO;
        this.volunteerAttendanceDAO = volunteerAttendanceDAO;
        this.codeDAO = codeDAO;
    }

    public List<Attendance> getChildren(Service service, Room room) {
        requireService(service);
        return attendanceDAO.findCheckedInByService(service.getServiceId(), room == null ? null : room.getRoomId());
    }

    /** Volunteers in the room, or hallway and counter volunteers when room is null. */
    public List<String> getVolunteers(Service service, Room room) {
        requireService(service);
        return volunteerAttendanceDAO.findVolunteerNames(service.getServiceId(), room == null ? null : room.getRoomId());
    }

    /**
     * Undo a mistaken check-in. The row is never deleted: status becomes Cancelled with
     * who and when. Returns true if the household code was closed because no children remain.
     */
    public boolean undoCheckIn(Person user, Service service, Attendance attendance) {
        requireService(service);
        if (user == null || !(user.isApprovedVolunteer() || user.hasRole(Role.ADMIN))) {
            throw new BusinessRuleException("Only approved volunteers and admins can undo a check-in.");
        }
        if (attendance == null) {
            throw new BusinessRuleException("Select the check-in to undo.");
        }
        DatabaseConnection db = DatabaseConnection.getInstance();
        try {
            db.beginTransaction();
            if (!attendanceDAO.cancel(attendance.getAttendanceId(), user.getPersonId())) {
                throw new BusinessRuleException(attendance.getChild() + " is no longer checked in.");
            }
            boolean closed = false;
            if (attendanceDAO.countCheckedInByCode(attendance.getCodeId()) == 0) {
                // The parent tag from the mistaken check-in no longer releases anyone.
                // Expired (not Void) so the family can still check in again this service.
                codeDAO.updateStatus(attendance.getCodeId(), CodeStatus.EXPIRED);
                closed = true;
            }
            db.commit();
            return closed;
        } catch (SQLException | RuntimeException e) {
            db.rollback();
            throw RegistrationService.wrap(e, "Undo failed and was rolled back.");
        }
    }

    private void requireService(Service service) {
        if (service == null) {
            throw new BusinessRuleException("Start your shift for a service first.");
        }
    }
}
