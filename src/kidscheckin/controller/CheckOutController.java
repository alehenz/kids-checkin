package kidscheckin.controller;

import java.util.List;
import kidscheckin.model.Attendance;
import kidscheckin.model.Household;
import kidscheckin.model.Room;
import kidscheckin.service.CheckInService;
import kidscheckin.service.CheckOutService;
import kidscheckin.service.CheckOutService.CodeLookup;
import kidscheckin.service.Session;

public class CheckOutController {

    private final CheckOutService checkOutService;
    private final CheckInService checkInService;
    private final Session session;

    public CheckOutController(CheckOutService checkOutService, CheckInService checkInService, Session session) {
        this.checkOutService = checkOutService;
        this.checkInService = checkInService;
        this.session = session;
    }

    public CodeLookup onCodeEntered(String code, Room room) {
        return checkOutService.verifyCode(code, session.getCurrentService(), room);
    }

    public boolean onCheckOut(CodeLookup lookup, List<Attendance> confirmed) {
        return checkOutService.checkOut(lookup, confirmed, session.getCurrentUser());
    }

    public List<Household> onSearchFamily(String term) {
        return checkInService.searchFamilies(term);
    }

    public List<Attendance> onFamilySelected(Household household, Room room) {
        return checkOutService.findChildrenForOverride(household, session.getCurrentService(), room);
    }

    public boolean onOverrideCheckOut(Household household, List<Attendance> confirmed, String nameOnId,
                                      boolean wrongCode, String approverUser, char[] approverPassword,
                                      String note, Room room) {
        return checkOutService.overrideCheckOut(household, confirmed, nameOnId, wrongCode, approverUser,
                new String(approverPassword), note, session.getCurrentUser(), session.getCurrentService(), room);
    }

    public Room getShiftRoom() {
        return session.getShiftRoom();
    }
}
