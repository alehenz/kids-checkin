package kidscheckin.controller;

import java.util.List;
import kidscheckin.model.Child;
import kidscheckin.model.ChildForm;
import kidscheckin.model.Household;
import kidscheckin.service.CheckInResult;
import kidscheckin.service.CheckInService;
import kidscheckin.service.RegistrationService;
import kidscheckin.service.Session;

/** Translates CheckInPanel events into service calls. No SQL, no business rules. */
public class CheckInController {

    private final CheckInService checkInService;
    private final RegistrationService registrationService;
    private final Session session;

    public CheckInController(CheckInService checkInService, RegistrationService registrationService, Session session) {
        this.checkInService = checkInService;
        this.registrationService = registrationService;
        this.session = session;
    }

    public List<Household> onSearch(String term) {
        return checkInService.searchFamilies(term);
    }

    public CheckInResult onCheckIn(Household household, List<Child> selected) {
        return checkInService.checkIn(household, selected, session.getCurrentService(),
                session.getCurrentUser(), session.getShift());
    }

    /** Alternate flow 6a: reprint after a printer failure. */
    public int onReprint(Household household) {
        return checkInService.reprintTags(household, session.getCurrentService(),
                session.getCurrentUser(), session.getShift());
    }

    /** Alternate flow 1a: Register family at counter («extend» of Check in child). */
    public Household onRegisterAtCounter(String familyName, String guardianFirst, String guardianLast,
                                         String phone, String email, List<ChildForm> children, boolean consent) {
        return registrationService.registerAtCounter(familyName, guardianFirst, guardianLast, phone, email,
                children, consent, session.getCurrentUser());
    }
}
