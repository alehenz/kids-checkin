package kidscheckin.service;

import java.time.LocalDateTime;
import java.util.List;
import kidscheckin.dao.RoomDAO;
import kidscheckin.dao.ServiceDAO;
import kidscheckin.dao.VolunteerAttendanceDAO;
import kidscheckin.model.Person;
import kidscheckin.model.Room;
import kidscheckin.model.Service;
import kidscheckin.model.VolunteerAttendance;
import kidscheckin.model.enums.Duty;

/** Use case: Check in volunteer. Every child check-in depends on this record existing. */
public class ShiftService {

    private final VolunteerAttendanceDAO volunteerAttendanceDAO;
    private final ServiceDAO serviceDAO;
    private final RoomDAO roomDAO;

    public ShiftService(VolunteerAttendanceDAO volunteerAttendanceDAO, ServiceDAO serviceDAO, RoomDAO roomDAO) {
        this.volunteerAttendanceDAO = volunteerAttendanceDAO;
        this.serviceDAO = serviceDAO;
        this.roomDAO = roomDAO;
    }

    public List<Service> getOpenServices() {
        return serviceDAO.findOpen();
    }

    public List<Room> getRooms() {
        return roomDAO.findAll();
    }

    public VolunteerAttendance startShift(Person volunteer, Service service, Duty duty, Room room) {
        if (!volunteer.isApprovedVolunteer()) {
            throw new BusinessRuleException("Only approved volunteers can start a shift.");
        }
        if (service == null || !service.isOpen()) {
            throw new BusinessRuleException("Select an open service.");
        }
        if (duty == Duty.ROOM && room == null) {
            throw new BusinessRuleException("Room duty requires a room.");
        }
        VolunteerAttendance existing = volunteerAttendanceDAO.findShift(volunteer.getPersonId(), service.getServiceId());
        if (existing != null) {
            return existing; // already checked in for this service; don't create a duplicate
        }
        Integer roomId = (duty == Duty.ROOM) ? room.getRoomId() : null;
        VolunteerAttendance shift = new VolunteerAttendance(0, service.getServiceId(),
                volunteer.getPersonId(), roomId, duty, LocalDateTime.now());
        volunteerAttendanceDAO.insert(shift);
        return shift;
    }

    public Room findRoom(Integer roomId) {
        return roomId == null ? null : roomDAO.findById(roomId);
    }
}
