package kidscheckin.dao;

import java.util.List;
import kidscheckin.model.Child;

public interface ChildDAO {

    List<Child> findByHousehold(int householdId);

    Child findById(int childId);

    /** Inserts and returns the generated child_id. */
    int insert(Child child, int enteredBy);

    /** Updates names, school, walking flag, and care data. */
    void update(Child child);
}
