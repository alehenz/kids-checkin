package kidscheckin.service;

import java.util.List;
import kidscheckin.dao.AuthorizedPickupDAO;
import kidscheckin.dao.ChildDAO;
import kidscheckin.dao.HouseholdDAO;
import kidscheckin.dao.PersonDAO;
import kidscheckin.dao.ReportDAO;
import kidscheckin.model.AuthorizedPickup;
import kidscheckin.model.Child;
import kidscheckin.model.ChildForm;
import kidscheckin.model.Household;
import kidscheckin.model.Person;
import kidscheckin.model.ReportTable;
import kidscheckin.model.enums.Role;

/** Parent-side use cases: Register child, Update profiles, Manage pickup list, View check-in history. */
public class FamilyService {

    private final HouseholdDAO householdDAO;
    private final PersonDAO personDAO;
    private final ChildDAO childDAO;
    private final AuthorizedPickupDAO pickupDAO;
    private final ReportDAO reportDAO;

    public FamilyService(HouseholdDAO householdDAO, PersonDAO personDAO, ChildDAO childDAO,
                         AuthorizedPickupDAO pickupDAO, ReportDAO reportDAO) {
        this.householdDAO = householdDAO;
        this.personDAO = personDAO;
        this.childDAO = childDAO;
        this.pickupDAO = pickupDAO;
        this.reportDAO = reportDAO;
    }

    /** Every parent action is scoped to the parent's own household; this is the guard. */
    private int householdOf(Person user) {
        AuthService.requireRole(user, Role.GUARDIAN, "manage family information");
        if (user.getHouseholdId() == null) {
            throw new BusinessRuleException("Your account is not linked to a family.");
        }
        return user.getHouseholdId();
    }

    public Household getHousehold(Person user) {
        int id = householdOf(user);
        Household h = householdDAO.findById(id);
        h.setChildren(childDAO.findByHousehold(id));
        return h;
    }

    public List<Person> getGuardians(Person user) {
        return personDAO.findByHousehold(householdOf(user));
    }

    public void updateHousehold(Person user, String name, String address) {
        householdDAO.update(householdOf(user), Validation.required(name, "Family name"), Validation.optional(address));
    }

    public void addChild(Person user, ChildForm form, boolean consent) {
        int id = householdOf(user);
        childDAO.insert(Validation.toChild(0, id, form, consent), user.getPersonId());
    }

    public void updateChild(Person user, Child existing, ChildForm form) {
        int id = householdOf(user);
        if (existing == null || existing.getHouseholdId() != id) {
            throw new BusinessRuleException("Select one of your children to update.");
        }
        // Consent was recorded at registration, so updates keep it.
        childDAO.update(Validation.toChild(existing.getChildId(), id, form, true));
    }

    /** Adds a second guardian (for example a spouse). They can claim their own login with their phone. */
    public void addGuardian(Person user, String firstName, String lastName, String phone, String email) {
        int id = householdOf(user);
        int personId = personDAO.insert(new Person(0, id, Validation.required(firstName, "First name"),
                Validation.required(lastName, "Last name"), null, Validation.email(email), Validation.phone(phone)));
        personDAO.addRole(personId, Role.GUARDIAN);
    }

    public List<AuthorizedPickup> getPickupList(Person user) {
        return pickupDAO.findByHousehold(householdOf(user));
    }

    public void addPickup(Person user, String fullName, String relationship, String phone, boolean restricted) {
        int id = householdOf(user);
        pickupDAO.insert(new AuthorizedPickup(0, id, Validation.required(fullName, "Full name"),
                Validation.optional(relationship), Validation.optional(phone), restricted));
    }

    public void removePickup(Person user, AuthorizedPickup pickup) {
        if (pickup == null) {
            throw new BusinessRuleException("Select a person to remove.");
        }
        pickupDAO.delete(pickup.getPickupId(), householdOf(user));
    }

    public ReportTable getHistory(Person user) {
        return reportDAO.householdHistory(householdOf(user));
    }
}
