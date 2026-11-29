package kidscheckin.model.workrequest;

import java.util.Set;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.enums.WorkRequestType;

/**
 * Guardian -> Pastoral Office: asks the pastor to remove a child or a guardian from the
 * family's records. Parents cannot remove records themselves. Accepting deactivates the
 * target (soft delete), so attendance history is kept.
 * Submitted -> Accepted | Declined | Cancelled.
 */
public class RemovalRequest extends WorkRequest {

    private Integer targetChildId;
    private Integer targetPersonId;
    private String targetName;

    public RemovalRequest() {
        super(WorkRequestStatus.SUBMITTED);
    }

    @Override
    public WorkRequestType getType() {
        return WorkRequestType.REMOVAL_REQUEST;
    }

    @Override
    protected Set<WorkRequestStatus> allowedNext() {
        if (getStatus() == WorkRequestStatus.SUBMITTED) {
            return next(WorkRequestStatus.ACCEPTED, WorkRequestStatus.DECLINED, WorkRequestStatus.CANCELLED);
        }
        return next();
    }

    @Override
    public String getSummary() {
        return getSenderName() + " asks to remove " + (targetChildId != null ? "child " : "guardian ")
                + targetName;
    }

    public boolean isForChild() {
        return targetChildId != null;
    }

    public Integer getTargetChildId() { return targetChildId; }
    public void setTargetChildId(Integer id) { this.targetChildId = id; }
    public Integer getTargetPersonId() { return targetPersonId; }
    public void setTargetPersonId(Integer id) { this.targetPersonId = id; }
    public String getTargetName() { return targetName; }
    public void setTargetName(String name) { this.targetName = name; }
}
