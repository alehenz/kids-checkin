package kidscheckin.model.workrequest;

import java.util.Set;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.enums.WorkRequestType;

/** Applicant -> Pastoral Office. Submitted -> Accepted | Declined | Cancelled. */
public class VolunteerApplicationRequest extends WorkRequest {

    public VolunteerApplicationRequest() {
        super(WorkRequestStatus.SUBMITTED);
    }

    @Override
    public WorkRequestType getType() {
        return WorkRequestType.VOLUNTEER_APPLICATION;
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
        return getSubjectName() + " applies to volunteer";
    }
}
