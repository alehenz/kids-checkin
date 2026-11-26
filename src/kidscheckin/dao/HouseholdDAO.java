package kidscheckin.dao;

import java.util.List;
import kidscheckin.model.Household;
import kidscheckin.model.enums.HouseholdStatus;

public interface HouseholdDAO {

    /** Households where the household, a parent, or a child name starts with the term. */
    List<Household> search(String term);

    Household findById(int householdId);

    /** Inserts and returns the generated household_id. */
    int insert(String name, String address, HouseholdStatus status);

    void update(int householdId, String name, String address);

    void updateStatus(int householdId, HouseholdStatus status);
}
