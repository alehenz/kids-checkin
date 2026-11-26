package kidscheckin.dao;

import java.util.List;
import kidscheckin.model.Attendance;

public interface AttendanceDAO {

    /** Inserts and sets the generated attendance_id on the object. */
    void insert(Attendance attendance);

    boolean isChildCheckedIn(int childId, int serviceId);

    int countCheckedInRoom(int roomId, int serviceId);

    int countCheckedInByService(int serviceId);

    /** Children still checked in under a code, in one room, with Child filled in. */
    List<Attendance> findCheckedInByCodeAndRoom(int codeId, int roomId);

    /** All children still checked in under a code, any room, with Child and room name filled in (reprint). */
    List<Attendance> findCheckedInByCode(int codeId);

    /** Children of a household still checked in to one room for one service (override flow). */
    List<Attendance> findCheckedInByHouseholdAndRoom(int householdId, int serviceId, int roomId);

    /** Roster: children checked in for a service, optionally one room, with Child and room name filled in. */
    List<Attendance> findCheckedInByService(int serviceId, Integer roomId);

    /** Names of rooms where children under this code are still checked in. */
    List<String> findRoomNamesWithCheckedInChildren(int codeId);

    int countCheckedInByCode(int codeId);

    /** Returns false if the row was no longer checked in (already processed). */
    boolean checkOut(int attendanceId, int volunteerId);

    /** No-code checkout approved by a second person. Returns false if no longer checked in. */
    boolean overrideCheckOut(int attendanceId, int volunteerId, int approverId, String releasedTo, String note);

    /** Undo check-in: status Cancelled with who and when. Returns false if no longer checked in. */
    boolean cancel(int attendanceId, int cancelledBy);
}
