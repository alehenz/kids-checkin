package kidscheckin.controller;

import java.time.LocalDateTime;
import java.util.List;
import kidscheckin.model.Enterprise;
import kidscheckin.model.Person;
import kidscheckin.model.enums.InterviewOutcome;
import kidscheckin.model.workrequest.InterviewRequest;
import kidscheckin.model.workrequest.OnboardingStatus;
import kidscheckin.model.workrequest.VolunteerApplicationRequest;
import kidscheckin.model.workrequest.WorkRequest;
import kidscheckin.service.OnboardingService;
import kidscheckin.service.Session;

/** Volunteer onboarding: the applicant's side and the pastor's side. */
public class OnboardingController {

    private final OnboardingService onboardingService;
    private final Session session;

    public OnboardingController(OnboardingService onboardingService, Session session) {
        this.onboardingService = onboardingService;
        this.session = session;
    }

    private Person me() {
        return session.getCurrentUser();
    }

    // Applicant
    public OnboardingStatus loadMyStatus() {
        session.setCurrentUser(onboardingService.reload(me())); // pick up changes made by the pastor
        return onboardingService.getStatus(me().getPersonId());
    }
    public List<WorkRequest> loadMyRequests() { return onboardingService.getMyRequests(me()); }
    public Person getMe() { return me(); }
    public String getChurchCode() { return onboardingService.getChurch().getPoliceOrgCode(); }
    public void onApply(String message) { onboardingService.apply(me(), message); }
    public void onSubmitPoliceCheck(boolean feePaid, boolean consent) { onboardingService.submitPoliceCheck(me(), feePaid, consent); }
    public void onConsentToDisclose() { onboardingService.consentToDisclose(me()); }
    public void onConfirmInterview(InterviewRequest i) { onboardingService.confirmInterview(me(), i); }

    // Pastor
    public List<WorkRequest> loadPastoralQueue() { return onboardingService.getPastoralQueue(me()); }
    public OnboardingStatus loadStatusOf(Person volunteer) { return onboardingService.getStatus(volunteer.getPersonId()); }
    public void onAccept(VolunteerApplicationRequest app, String reply) { onboardingService.acceptApplication(me(), app, reply); }
    public void onDecline(VolunteerApplicationRequest app, String reason) { onboardingService.declineApplication(me(), app, reason); }
    public void onScheduleInterview(Person v, LocalDateTime when, String note) { onboardingService.scheduleInterview(me(), v, when, note); }
    public void onCompleteInterview(InterviewRequest i, InterviewOutcome o, String notes) { onboardingService.completeInterview(me(), i, o, notes); }
    public void onCancelInterview(InterviewRequest i) { onboardingService.cancelInterview(me(), i); }
    public Enterprise loadChurch() { return onboardingService.getChurch(); }
    public void onSaveChurchCode(String code) { onboardingService.setPoliceOrgCode(me(), code); }
}
