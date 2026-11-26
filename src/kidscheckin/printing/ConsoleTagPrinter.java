package kidscheckin.printing;

import kidscheckin.model.Child;
import kidscheckin.model.Household;
import kidscheckin.model.HouseholdCode;
import kidscheckin.model.Room;
import kidscheckin.model.Service;

/** Simulates the sticker printer by writing tags to the console. */
public class ConsoleTagPrinter implements TagPrinter {

    private static final String LINE = "+------------------------------------+";

    @Override
    public void printChildTag(Child child, Room room, HouseholdCode code, Service service, boolean reprint) {
        System.out.println(LINE);
        row(reprint ? "CHILD TAG  ** REPRINT **" : "CHILD TAG");
        row(child.getFullName());
        row("Room: " + room.getName());
        row("Service: " + service.getName());
        // Allergies print in full: anyone handing out snacks must see them.
        row(child.hasAllergies() ? "ALLERGIES: " + child.getAllergies() : "Allergies: none listed");
        // Disability and care details stay private; the tag only carries a flag.
        if (child.hasCareAlert()) {
            row("** SEE CARE NOTES **");
        }
        row("Code: " + code.getCode());
        row("[BARCODE: *" + code.getCode() + "*]");
        System.out.println(LINE);
    }

    @Override
    public void printParentTag(Household household, HouseholdCode code, Service service, int childCount,
                               boolean reprint) {
        System.out.println(LINE);
        row(reprint ? "PARENT TAG  ** REPRINT **" : "PARENT PICKUP TAG");
        row(household.getName());
        row("Service: " + service.getName());
        row("Children: " + childCount);
        row("Code: " + code.getCode());
        row("[BARCODE: *" + code.getCode() + "*]");
        row("Present this tag at pickup.");
        System.out.println(LINE);
    }

    private void row(String text) {
        String t = text.length() > 34 ? text.substring(0, 34) : text;
        System.out.printf("| %-34s |%n", t);
    }
}
