package kidscheckin.service;

import java.util.Map;
import kidscheckin.model.Child;
import kidscheckin.model.HouseholdCode;
import kidscheckin.model.Room;

public class CheckInResult {
    private final HouseholdCode code;
    private final Map<Child, Room> assignments;

    public CheckInResult(HouseholdCode code, Map<Child, Room> assignments) {
        this.code = code;
        this.assignments = assignments;
    }

    public HouseholdCode getCode() { return code; }
    public Map<Child, Room> getAssignments() { return assignments; }
}
