package kidscheckin.dao;

import java.util.List;
import kidscheckin.model.AuthorizedPickup;

public interface AuthorizedPickupDAO {

    List<AuthorizedPickup> findByHousehold(int householdId);

    /** Inserts and returns the generated pickup_id. */
    int insert(AuthorizedPickup pickup);

    void delete(int pickupId, int householdId);

    void moveToHousehold(int fromHouseholdId, int toHouseholdId);
}
