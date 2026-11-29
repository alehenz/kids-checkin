package kidscheckin.dao;

import java.util.List;
import kidscheckin.model.Household;
import kidscheckin.model.enums.HouseholdStatus;

public interface HouseholdDAO {

    /** Households where the household, a parent, or a child name starts with the term. */
    List<Household> search(String term);

    /** Pastor view: also finds Inactive and Merged families. */
    List<Household> searchAll(String term);

    Household findById(int householdId);

    void markMerged(int duplicateId, int keptId);

    /** Inserts and returns the generated household_id. */
    int insert(String name, String address, HouseholdStatus status);

    void update(int householdId, String name, String address);

    void updateStatus(int householdId, HouseholdStatus status);
}
