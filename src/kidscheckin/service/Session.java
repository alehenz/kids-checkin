package kidscheckin.service;

import kidscheckin.model.Person;
import kidscheckin.model.Room;
import kidscheckin.model.Service;
import kidscheckin.model.VolunteerAttendance;
import kidscheckin.model.enums.Role;

/** Who is logged in and which shift they are working. */
public class Session {
    private Person currentUser;
    private Service currentService;
    private VolunteerAttendance shift;
    private Room shiftRoom; // null unless duty is Room

    public Person getCurrentUser() { return currentUser; }
    public void setCurrentUser(Person p) { this.currentUser = p; }

    public Service getCurrentService() { return currentService; }
    public VolunteerAttendance getShift() { return shift; }
    public Room getShiftRoom() { return shiftRoom; }

    public void startShift(Service service, VolunteerAttendance shift, Room room) {
        this.currentService = service;
        this.shift = shift;
        this.shiftRoom = room;
    }

    public boolean hasShift() {
        return shift != null;
    }

    public boolean hasRole(Role role) {
        return currentUser != null && currentUser.hasRole(role);
    }
}
