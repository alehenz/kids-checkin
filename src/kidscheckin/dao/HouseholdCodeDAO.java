package kidscheckin.dao;

import kidscheckin.model.HouseholdCode;
import kidscheckin.model.enums.CodeStatus;

public interface HouseholdCodeDAO {

    /** The household's code for this service, in any status, or null. */
    HouseholdCode findByHouseholdAndService(int householdId, int serviceId);

    /** The code as typed or scanned, within one service, or null. */
    HouseholdCode findByCode(int serviceId, String code);

    /** Inserts a new code and returns it with its generated code_id. */
    HouseholdCode insert(int householdId, int serviceId, String code);

    void updateStatus(int codeId, CodeStatus status);

    /** Services where BOTH households have a code; a merge must not combine them. */
    int countSharedServices(int householdA, int householdB);

    void moveToHousehold(int fromHouseholdId, int toHouseholdId);
}
