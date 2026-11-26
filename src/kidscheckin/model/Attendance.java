package kidscheckin.model;

import java.time.LocalDateTime;
import kidscheckin.model.enums.AttendanceStatus;

public class Attendance {
    private int attendanceId;
    private int childId;
    private int roomId;
    private int codeId;
    private LocalDateTime checkinTime;
    private int checkinVolunteerId;
    private LocalDateTime checkoutTime;
    private Integer checkoutVolunteerId;
    private AttendanceStatus status;
    private boolean override;
    private Integer overrideApproverId;
    private String roomOverrideReason;

    private String releasedTo;      // override only: who the child was released to
    private String overrideNote;
    private Integer cancelledBy;    // undo audit trail
    private LocalDateTime cancelledAt;

    private Child child;      // optional, filled in by queries that join CHILD for display
    private String roomName;  // optional, filled in by roster queries

    public Attendance(int attendanceId, int childId, int roomId, int codeId,
                      LocalDateTime checkinTime, int checkinVolunteerId,
                      LocalDateTime checkoutTime, Integer checkoutVolunteerId,
                      AttendanceStatus status, boolean override,
                      Integer overrideApproverId, String roomOverrideReason) {
        this.attendanceId = attendanceId;
        this.childId = childId;
        this.roomId = roomId;
        this.codeId = codeId;
        this.checkinTime = checkinTime;
        this.checkinVolunteerId = checkinVolunteerId;
        this.checkoutTime = checkoutTime;
        this.checkoutVolunteerId = checkoutVolunteerId;
        this.status = status;
        this.override = override;
        this.overrideApproverId = overrideApproverId;
        this.roomOverrideReason = roomOverrideReason;
    }

    /** Convenience constructor for a new check-in before it is saved. */
    public static Attendance newCheckIn(int childId, int roomId, int codeId, int volunteerId) {
        return new Attendance(0, childId, roomId, codeId, LocalDateTime.now(), volunteerId,
                null, null, AttendanceStatus.CHECKED_IN, false, null, null);
    }

    public boolean isCheckedIn() {
        return status == AttendanceStatus.CHECKED_IN;
    }

    public int getAttendanceId() { return attendanceId; }
    public void setAttendanceId(int id) { this.attendanceId = id; }
    public int getChildId() { return childId; }
    public int getRoomId() { return roomId; }
    public int getCodeId() { return codeId; }
    public LocalDateTime getCheckinTime() { return checkinTime; }
    public int getCheckinVolunteerId() { return checkinVolunteerId; }
    public LocalDateTime getCheckoutTime() { return checkoutTime; }
    public Integer getCheckoutVolunteerId() { return checkoutVolunteerId; }
    public AttendanceStatus getStatus() { return status; }
    public boolean isOverride() { return override; }
    public Integer getOverrideApproverId() { return overrideApproverId; }
    public String getRoomOverrideReason() { return roomOverrideReason; }
    public String getReleasedTo() { return releasedTo; }
    public void setReleasedTo(String releasedTo) { this.releasedTo = releasedTo; }
    public String getOverrideNote() { return overrideNote; }
    public void setOverrideNote(String overrideNote) { this.overrideNote = overrideNote; }
    public Integer getCancelledBy() { return cancelledBy; }
    public void setCancelledBy(Integer cancelledBy) { this.cancelledBy = cancelledBy; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public Child getChild() { return child; }
    public void setChild(Child child) { this.child = child; }

    @Override
    public String toString() {
        String name = child != null ? child.getFullName() : "Child #" + childId;
        return roomName != null ? name + "  (" + roomName + ")" : name;
    }
}
