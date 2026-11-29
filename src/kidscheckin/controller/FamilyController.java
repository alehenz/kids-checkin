package kidscheckin.controller;

import java.util.List;
import kidscheckin.model.AuthorizedPickup;
import kidscheckin.model.Child;
import kidscheckin.model.ChildForm;
import kidscheckin.model.Household;
import kidscheckin.model.Person;
import kidscheckin.model.ReportTable;
import kidscheckin.service.FamilyService;
import kidscheckin.service.Session;

public class FamilyController {

    private final FamilyService familyService;
    private final Session session;

    public FamilyController(FamilyService familyService, Session session) {
        this.familyService = familyService;
        this.session = session;
    }

    private Person me() {
        return session.getCurrentUser();
    }

    public Household loadHousehold() { return familyService.getHousehold(me()); }
    public List<Person> loadGuardians() { return familyService.getGuardians(me()); }
    public void onSaveHousehold(String name, String address) { familyService.updateHousehold(me(), name, address); }
    public void onAddChild(ChildForm form, boolean consent) { familyService.addChild(me(), form, consent); }
    public void onUpdateChild(Child child, ChildForm form) { familyService.updateChild(me(), child, form); }

    public void onAddGuardian(String first, String last, String phone, String email) {
        familyService.addGuardian(me(), first, last, phone, email);
    }

    public List<AuthorizedPickup> loadPickups() { return familyService.getPickupList(me()); }

    public void onAddPickup(String name, String relationship, String phone, boolean restricted) {
        familyService.addPickup(me(), name, relationship, phone, restricted);
    }

    public void onRemovePickup(AuthorizedPickup pickup) { familyService.removePickup(me(), pickup); }
    public ReportTable loadHistory() { return familyService.getHistory(me()); }
    public void onRequestChildRemoval(Child child, String reason) { familyService.requestRemoval(me(), child, null, reason); }
    public void onRequestGuardianRemoval(Person guardian, String reason) { familyService.requestRemoval(me(), null, guardian, reason); }
}
