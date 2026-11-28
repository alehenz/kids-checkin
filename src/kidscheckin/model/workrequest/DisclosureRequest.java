package kidscheckin.model.workrequest;

import java.util.Set;
import kidscheckin.model.enums.CheckResult;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.enums.WorkRequestType;

/**
 * Volunteer -> Records Check Unit: written consent to disclose a released result to the church.
 * The police copy the result from their own record, so the applicant never handles the file.
 * Submitted -> Disclosed.
 */
public class DisclosureRequest extends WorkRequest {

    private int policeCheckId;
    private CheckResult disclosedResult; // filled in by the police when disclosed

    public DisclosureRequest() {
        super(WorkRequestStatus.SUBMITTED);
    }

    @Override
    public WorkRequestType getType() {
        return WorkRequestType.DISCLOSURE;
    }

    @Override
    protected Set<WorkRequestStatus> allowedNext() {
        if (getStatus() == WorkRequestStatus.SUBMITTED) {
            return next(WorkRequestStatus.DISCLOSED);
        }
        return next();
    }

    @Override
    public String getSummary() {
        return getSubjectName() + " consents to share check #" + policeCheckId + " with the church";
    }

    public int getPoliceCheckId() { return policeCheckId; }
    public void setPoliceCheckId(int id) { this.policeCheckId = id; }
    public CheckResult getDisclosedResult() { return disclosedResult; }
    public void setDisclosedResult(CheckResult r) { this.disclosedResult = r; }
}
