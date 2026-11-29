package kidscheckin.dao;

import java.util.List;
import kidscheckin.model.Child;

public interface ChildDAO {

    /** ACTIVE children only: what check-in and parents see. */
    List<Child> findByHousehold(int householdId);

    /** Every child, including deactivated ones: what the pastor sees in Family records. */
    List<Child> findAllByHousehold(int householdId);

    void deactivate(int childId, int deactivatedBy, String reason);

    void reactivate(int childId);

    /** Permanent delete. Only call when countHistory() is 0. */
    void delete(int childId);

    /** Attendance rows, incidents, and work requests that reference the child. */
    int countHistory(int childId);

    boolean isCheckedIn(int childId);

    void moveToHousehold(int fromHouseholdId, int toHouseholdId);

    Child findById(int childId);

    /** Inserts and returns the generated child_id. */
    int insert(Child child, int enteredBy);

    /** Updates names, school, walking flag, and care data. */
    void update(Child child);
}
