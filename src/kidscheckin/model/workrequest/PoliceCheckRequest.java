package kidscheckin.model.workrequest;

import java.util.Set;
import kidscheckin.model.enums.CheckResult;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.enums.WorkRequestType;

/**
 * Volunteer (church) -> Records Check Unit (police): a vulnerable sector check.
 * Submitted -> Assigned (supervisor) -> Completed (clerk) -> Released (supervisor, to the applicant).
 */
public class PoliceCheckRequest extends WorkRequest {

    private boolean feePaid;
    private String orgCode;
    private CheckResult result; // visible to the applicant only once Released

    public PoliceCheckRequest() {
        super(WorkRequestStatus.SUBMITTED);
    }

    @Override
    public WorkRequestType getType() {
        return WorkRequestType.POLICE_CHECK;
    }

    @Override
    protected Set<WorkRequestStatus> allowedNext() {
        switch (getStatus()) {
            case SUBMITTED: return next(WorkRequestStatus.ASSIGNED, WorkRequestStatus.CANCELLED);
            case ASSIGNED: return next(WorkRequestStatus.ASSIGNED, WorkRequestStatus.COMPLETED);
            case COMPLETED: return next(WorkRequestStatus.RELEASED);
            default: return next();
        }
    }

    @Override
    public String getSummary() {
        return "Vulnerable sector check for " + getSubjectName() + " (org code " + orgCode + ")";
    }

    public boolean isFeePaid() { return feePaid; }
    public void setFeePaid(boolean feePaid) { this.feePaid = feePaid; }
    public String getOrgCode() { return orgCode; }
    public void setOrgCode(String orgCode) { this.orgCode = orgCode; }
    public CheckResult getResult() { return result; }
    public void setResult(CheckResult result) { this.result = result; }
}
