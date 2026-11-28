package kidscheckin.controller;

import java.util.List;
import kidscheckin.model.Person;
import kidscheckin.model.enums.CheckResult;
import kidscheckin.model.enums.Role;
import kidscheckin.model.workrequest.WorkRequest;
import kidscheckin.service.PoliceRecordsService;
import kidscheckin.service.Session;

public class PoliceController {

    private final PoliceRecordsService policeService;
    private final Session session;

    public PoliceController(PoliceRecordsService policeService, Session session) {
        this.policeService = policeService;
        this.session = session;
    }

    private Person me() {
        return session.getCurrentUser();
    }

    public boolean isSupervisor() { return me().hasRole(Role.POLICE_SUPERVISOR); }
    public boolean isClerk() { return me().hasRole(Role.POLICE_CLERK); }
    public int myId() { return me().getPersonId(); }
    public List<WorkRequest> loadQueue() { return policeService.getUnitQueue(me()); }
    public List<Person> loadClerks() { return policeService.getClerks(me()); }
    public void onAssign(WorkRequest r, Person clerk) { policeService.assign(me(), r, clerk); }
    public void onComplete(WorkRequest r, CheckResult result, String notes) { policeService.complete(me(), r, result, notes); }
    public void onRelease(WorkRequest r) { policeService.release(me(), r); }
    public void onProcessDisclosure(WorkRequest r) { policeService.processDisclosure(me(), r); }
}
