package kidscheckin.model.workrequest;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.enums.WorkRequestType;

/**
 * Base class for every work request exchanged between people and organizations.
 * Each subclass defines its own lifecycle in allowedNext(): this is where the
 * polymorphism lives, so services never hard-code transitions.
 */
public abstract class WorkRequest {

    private int requestId;
    private WorkRequestStatus status;
    private int senderId;
    private String senderName;
    private int receiverOrgId;
    private String receiverOrgName;
    private Integer assignedTo;
    private String assignedName;
    private int subjectId;
    private String subjectName;
    private String message;
    private String resolution;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime resolvedAt;

    protected WorkRequest(WorkRequestStatus initialStatus) {
        this.status = initialStatus;
        this.createdAt = LocalDateTime.now();
    }

    public abstract WorkRequestType getType();

    /** Statuses this request may move to from its current status. */
    protected abstract Set<WorkRequestStatus> allowedNext();

    /** One line describing the request for queues and history tables. */
    public abstract String getSummary();

    public boolean canMoveTo(WorkRequestStatus next) {
        return allowedNext().contains(next);
    }

    /** Changes status, enforcing the subclass lifecycle. Terminal statuses set resolvedAt. */
    public void moveTo(WorkRequestStatus next) {
        if (!canMoveTo(next)) {
            throw new IllegalStateException(getType() + " #" + requestId + " cannot move from "
                    + status + " to " + next + ".");
        }
        status = next;
        updatedAt = LocalDateTime.now();
        if (allowedNext().isEmpty()) {
            resolvedAt = updatedAt;
        }
    }

    public boolean isOpen() {
        return !allowedNext().isEmpty();
    }

    /** Helper for subclasses. */
    protected static Set<WorkRequestStatus> next(WorkRequestStatus... statuses) {
        Set<WorkRequestStatus> set = EnumSet.noneOf(WorkRequestStatus.class);
        for (WorkRequestStatus s : statuses) {
            set.add(s);
        }
        return set;
    }

    // Getters and setters (setters are for DAO mapping and service updates)
    public int getRequestId() { return requestId; }
    public void setRequestId(int id) { this.requestId = id; }
    public WorkRequestStatus getStatus() { return status; }
    public void setStatus(WorkRequestStatus status) { this.status = status; }
    public int getSenderId() { return senderId; }
    public void setSenderId(int id) { this.senderId = id; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String name) { this.senderName = name; }
    public int getReceiverOrgId() { return receiverOrgId; }
    public void setReceiverOrgId(int id) { this.receiverOrgId = id; }
    public String getReceiverOrgName() { return receiverOrgName; }
    public void setReceiverOrgName(String name) { this.receiverOrgName = name; }
    public Integer getAssignedTo() { return assignedTo; }
    public void setAssignedTo(Integer id) { this.assignedTo = id; }
    public String getAssignedName() { return assignedName; }
    public void setAssignedName(String name) { this.assignedName = name; }
    public int getSubjectId() { return subjectId; }
    public void setSubjectId(int id) { this.subjectId = id; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String name) { this.subjectName = name; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getResolution() { return resolution; }
    public void setResolution(String resolution) { this.resolution = resolution; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime t) { this.createdAt = t; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime t) { this.updatedAt = t; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime t) { this.resolvedAt = t; }

    @Override
    public String toString() {
        return "#" + requestId + " " + getType() + " (" + status + "): " + getSummary();
    }
}
