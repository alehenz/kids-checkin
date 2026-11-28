package kidscheckin.model.workrequest;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import kidscheckin.model.enums.InterviewOutcome;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.enums.WorkRequestType;

/** Pastor -> volunteer. Scheduled -> Confirmed (volunteer) -> Completed (pastor), or Cancelled. */
public class InterviewRequest extends WorkRequest {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("EEE MMM d, h:mm a");

    private LocalDateTime scheduledAt;
    private InterviewOutcome outcome;

    public InterviewRequest() {
        super(WorkRequestStatus.SCHEDULED);
    }

    @Override
    public WorkRequestType getType() {
        return WorkRequestType.INTERVIEW;
    }

    @Override
    protected Set<WorkRequestStatus> allowedNext() {
        switch (getStatus()) {
            case SCHEDULED: return next(WorkRequestStatus.CONFIRMED, WorkRequestStatus.COMPLETED, WorkRequestStatus.CANCELLED);
            case CONFIRMED: return next(WorkRequestStatus.COMPLETED, WorkRequestStatus.CANCELLED);
            default: return next();
        }
    }

    @Override
    public String getSummary() {
        return "Interview with " + getSubjectName()
                + (scheduledAt != null ? " on " + scheduledAt.format(FMT) : "");
    }

    public LocalDateTime getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(LocalDateTime t) { this.scheduledAt = t; }
    public InterviewOutcome getOutcome() { return outcome; }
    public void setOutcome(InterviewOutcome outcome) { this.outcome = outcome; }
}
