package kidscheckin.model;

import java.util.ArrayList;
import java.util.List;
import kidscheckin.model.enums.HouseholdStatus;

public class Household {
    private int householdId;
    private String name;
    private String address;
    private HouseholdStatus status;
    private final List<Child> children = new ArrayList<>();

    public Household(int householdId, String name, String address, HouseholdStatus status) {
        this.householdId = householdId;
        this.name = name;
        this.address = address;
        this.status = status;
    }

    public int getHouseholdId() { return householdId; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public HouseholdStatus getStatus() { return status; }

    public List<Child> getChildren() { return children; }

    public void setChildren(List<Child> list) {
        children.clear();
        children.addAll(list);
    }

    public boolean isActive() {
        return status == HouseholdStatus.ACTIVE || status == HouseholdStatus.PENDING;
    }

    @Override
    public String toString() {
        return status == HouseholdStatus.ACTIVE ? name : name + " (" + status + ")";
    }
}
