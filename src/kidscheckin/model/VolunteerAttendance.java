package kidscheckin.model;

import java.time.LocalDateTime;
import kidscheckin.model.enums.Duty;

/** A volunteer's shift: which service, which duty, and which room (Room duty only). */
public class VolunteerAttendance {
    private int volAttId;
    private int serviceId;
    private int personId;
    private Integer roomId; // null for Hallway and Counter duty
    private Duty duty;
    private LocalDateTime checkinTime;

    public VolunteerAttendance(int volAttId, int serviceId, int personId, Integer roomId,
                               Duty duty, LocalDateTime checkinTime) {
        this.volAttId = volAttId;
        this.serviceId = serviceId;
        this.personId = personId;
        this.roomId = roomId;
        this.duty = duty;
        this.checkinTime = checkinTime;
    }

    public int getVolAttId() { return volAttId; }
    public void setVolAttId(int id) { this.volAttId = id; }
    public int getServiceId() { return serviceId; }
    public int getPersonId() { return personId; }
    public Integer getRoomId() { return roomId; }
    public Duty getDuty() { return duty; }
    public LocalDateTime getCheckinTime() { return checkinTime; }
}
