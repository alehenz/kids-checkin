package kidscheckin.printing;

import kidscheckin.model.Child;
import kidscheckin.model.Household;
import kidscheckin.model.HouseholdCode;
import kidscheckin.model.Room;
import kidscheckin.model.Service;

/**
 * Strategy interface for tag printing. The service layer depends only on this,
 * so swapping console output for a real label printer touches no business logic.
 */
public interface TagPrinter {

    /** reprint = true marks the tag as a reprint, so a duplicate sticker is identifiable. */
    void printChildTag(Child child, Room room, HouseholdCode code, Service service, boolean reprint);

    void printParentTag(Household household, HouseholdCode code, Service service, int childCount, boolean reprint);
}
