package kidscheckin.model;

import java.time.LocalDate;
import kidscheckin.model.enums.ClearanceStatus;

public class VolunteerProfile {
    private ClearanceStatus status;
    private LocalDate checkDate;
    private Integer reviewedBy;

    public VolunteerProfile(ClearanceStatus status, LocalDate checkDate, Integer reviewedBy) {
        this.status = status;
        this.checkDate = checkDate;
        this.reviewedBy = reviewedBy;
    }

    public boolean isApproved() {
        return status == ClearanceStatus.APPROVED;
    }

    public ClearanceStatus getStatus() { return status; }
    public LocalDate getCheckDate() { return checkDate; }
    public Integer getReviewedBy() { return reviewedBy; }
}
