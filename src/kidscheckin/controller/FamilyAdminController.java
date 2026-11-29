package kidscheckin.controller;

import java.util.List;
import kidscheckin.model.Child;
import kidscheckin.model.Household;
import kidscheckin.model.Person;
import kidscheckin.model.workrequest.RemovalRequest;
import kidscheckin.service.FamilyAdminService;
import kidscheckin.service.Session;

public class FamilyAdminController {

    private final FamilyAdminService service;
    private final Session session;

    public FamilyAdminController(FamilyAdminService service, Session session) {
        this.service = service;
        this.session = session;
    }

    private Person me() {
        return session.getCurrentUser();
    }

    public List<Household> onSearch(String term) { return service.search(me(), term); }
    public List<Child> loadChildren(Household h) { return service.getChildren(me(), h); }
    public List<Person> loadMembers(Household h) { return service.getMembers(me(), h); }
    public List<RemovalRequest> loadRemovalQueue() { return service.getRemovalQueue(me()); }
    public void onDeactivateChild(Child c, String reason) { service.deactivateChild(me(), c, reason); }
    public void onReactivateChild(Child c) { service.reactivateChild(me(), c); }
    public void onDeleteChild(Child c) { service.deleteChild(me(), c); }
    public void onDeactivateGuardian(Person p, String reason) { service.deactivateGuardian(me(), p, reason); }
    public void onReactivateGuardian(Person p) { service.reactivateGuardian(me(), p); }
    public void onDeleteGuardian(Person p) { service.deleteGuardian(me(), p); }
    public void onMerge(Household duplicate, Household keep) { service.merge(me(), duplicate, keep); }
    public void onAcceptRemoval(RemovalRequest r, String note) { service.acceptRemoval(me(), r, note); }
    public void onDeclineRemoval(RemovalRequest r, String reason) { service.declineRemoval(me(), r, reason); }
}
