package kidscheckin.dao;

import java.util.List;
import kidscheckin.model.VolunteerAttendance;

public interface VolunteerAttendanceDAO {

    /** Inserts and sets the generated vol_att_id on the object. */
    void insert(VolunteerAttendance shift);

    /** The volunteer's shift for this service, or null if not checked in. */
    VolunteerAttendance findShift(int personId, int serviceId);

    /** "Name (Duty)" for volunteers in a room, or for non-room duties when roomId is null. */
    List<String> findVolunteerNames(int serviceId, Integer roomId);
}
