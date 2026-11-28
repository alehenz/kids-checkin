package kidscheckin.model.workrequest;

import kidscheckin.model.enums.CheckResult;
import kidscheckin.model.enums.InterviewOutcome;
import kidscheckin.model.enums.WorkRequestStatus;

/**
 * The latest request of each type for one volunteer. The two describe methods are
 * the privacy rule in code: the applicant sees their released result; the church
 * sees a result only after the police disclose it with the applicant's consent.
 */
public class OnboardingStatus {

    private final VolunteerApplicationRequest application;
    private final PoliceCheckRequest policeCheck;
    private final DisclosureRequest disclosure;
    private final InterviewRequest interview;

    public OnboardingStatus(VolunteerApplicationRequest application, PoliceCheckRequest policeCheck,
                            DisclosureRequest disclosure, InterviewRequest interview) {
        this.application = application;
        this.policeCheck = policeCheck;
        this.disclosure = disclosure;
        this.interview = interview;
    }

    public VolunteerApplicationRequest getApplication() { return application; }
    public PoliceCheckRequest getPoliceCheck() { return policeCheck; }
    public DisclosureRequest getDisclosure() { return disclosure; }
    public InterviewRequest getInterview() { return interview; }

    public boolean isApplicationAccepted() {
        return application != null && application.getStatus() == WorkRequestStatus.ACCEPTED;
    }

    public boolean isResultReleasedToApplicant() {
        return policeCheck != null && policeCheck.getStatus() == WorkRequestStatus.RELEASED;
    }

    public boolean isDisclosedClear() {
        return disclosure != null && disclosure.getStatus() == WorkRequestStatus.DISCLOSED
                && disclosure.getDisclosedResult() == CheckResult.CLEAR;
    }

    public boolean isInterviewPassed() {
        return interview != null && interview.getStatus() == WorkRequestStatus.COMPLETED
                && interview.getOutcome() == InterviewOutcome.PASSED;
    }

    /** The approval gate: disclosed Clear result and a passed interview. */
    public boolean isReadyForApproval() {
        return isDisclosedClear() && isInterviewPassed();
    }

    public String describeForApplicant() {
        StringBuilder sb = new StringBuilder();
        sb.append("1. Application: ").append(application == null ? "not submitted" : application.getStatus()).append('\n');
        sb.append("2. Police check: ");
        if (policeCheck == null) {
            sb.append("not submitted");
        } else if (isResultReleasedToApplicant()) {
            sb.append("Released to you. Result: ").append(policeCheck.getResult());
        } else {
            sb.append(policeCheck.getStatus()).append(" (results take about a month)");
        }
        sb.append('\n');
        sb.append("3. Consent to share with the church: ")
          .append(disclosure == null ? "not given" : disclosure.getStatus()).append('\n');
        sb.append("4. Interview: ").append(interviewText()).append('\n');
        return sb.toString();
    }

    public String describeForChurch() {
        StringBuilder sb = new StringBuilder();
        sb.append("1. Application: ").append(application == null ? "none" : application.getStatus()).append('\n');
        // The church may see that a check exists, never its result before disclosure.
        sb.append("2. Police check: ").append(policeCheck == null ? "not submitted" : policeCheck.getStatus())
          .append(" (result not visible to the church)").append('\n');
        sb.append("3. Disclosure: ");
        if (disclosure == null) {
            sb.append("volunteer has not consented to share yet");
        } else if (disclosure.getStatus() == WorkRequestStatus.DISCLOSED) {
            sb.append("Disclosed by police. Result: ").append(disclosure.getDisclosedResult());
        } else {
            sb.append("consent given, awaiting police release");
        }
        sb.append('\n');
        sb.append("4. Interview: ").append(interviewText()).append('\n');
        sb.append('\n').append(isReadyForApproval() ? "READY FOR APPROVAL" : "Not ready for approval yet");
        return sb.toString();
    }

    private String interviewText() {
        if (interview == null) {
            return "not scheduled";
        }
        String s = interview.getSummary() + " [" + interview.getStatus() + "]";
        return interview.getOutcome() != null ? s + " Outcome: " + interview.getOutcome() : s;
    }
}
