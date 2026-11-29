package kidscheckin.service;

import java.util.List;
import kidscheckin.dao.AuthorizedPickupDAO;
import kidscheckin.dao.ChildDAO;
import kidscheckin.dao.EnterpriseDAO;
import kidscheckin.dao.WorkRequestDAO;
import kidscheckin.dao.HouseholdDAO;
import kidscheckin.dao.PersonDAO;
import kidscheckin.dao.ReportDAO;
import kidscheckin.model.AuthorizedPickup;
import kidscheckin.model.Child;
import kidscheckin.model.ChildForm;
import kidscheckin.model.Household;
import kidscheckin.model.Person;
import kidscheckin.model.ReportTable;
import kidscheckin.model.enums.OrganizationType;
import kidscheckin.model.enums.Role;
import kidscheckin.model.workrequest.RemovalRequest;
import kidscheckin.model.workrequest.WorkRequest;

/** Parent-side use cases: Register child, Update profiles, Manage pickup list, View check-in history. */
public class FamilyService {

    private final HouseholdDAO householdDAO;
    private final PersonDAO personDAO;
    private final ChildDAO childDAO;
    private final AuthorizedPickupDAO pickupDAO;
    private final ReportDAO reportDAO;
    private final WorkRequestDAO workRequestDAO;
    private final EnterpriseDAO enterpriseDAO;

    public FamilyService(HouseholdDAO householdDAO, PersonDAO personDAO, ChildDAO childDAO,
                         AuthorizedPickupDAO pickupDAO, ReportDAO reportDAO,
                         WorkRequestDAO workRequestDAO, EnterpriseDAO enterpriseDAO) {
        this.householdDAO = householdDAO;
        this.personDAO = personDAO;
        this.childDAO = childDAO;
        this.pickupDAO = pickupDAO;
        this.reportDAO = reportDAO;
        this.workRequestDAO = workRequestDAO;
        this.enterpriseDAO = enterpriseDAO;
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

    /**
     * Work request: Removal Request (guardian -> Pastoral Office). Parents cannot delete
     * records; only the pastor acts on the request. Exactly one of child or guardian is given.
     */
    public void requestRemoval(Person user, Child child, Person guardian, String reason) {
        int id = householdOf(user);
        if ((child == null) == (guardian == null)) {
            throw new BusinessRuleException("Select the child or guardian to remove.");
        }
        if (child != null && child.getHouseholdId() != id) {
            throw new BusinessRuleException("Select one of your own children.");
        }
        if (guardian != null && (guardian.getHouseholdId() == null || guardian.getHouseholdId() != id)) {
            throw new BusinessRuleException("Select a guardian in your own family.");
        }
        for (WorkRequest r : workRequestDAO.findBySubject(user.getPersonId())) {
            if (r instanceof RemovalRequest && r.isOpen()) {
                RemovalRequest rr = (RemovalRequest) r;
                boolean same = child != null ? Integer.valueOf(child.getChildId()).equals(rr.getTargetChildId())
                        : Integer.valueOf(guardian.getPersonId()).equals(rr.getTargetPersonId());
                if (same) {
                    throw new BusinessRuleException("You already asked the pastor to remove this person.");
                }
            }
        }
        RemovalRequest r = new RemovalRequest();
        r.setSenderId(user.getPersonId());
        r.setSubjectId(user.getPersonId());
        r.setReceiverOrgId(enterpriseDAO.findOrganization(OrganizationType.PASTORAL_OFFICE).getOrgId());
        r.setTargetChildId(child != null ? child.getChildId() : null);
        r.setTargetPersonId(guardian != null ? guardian.getPersonId() : null);
        r.setMessage(Validation.required(reason, "A reason for the pastor"));
        workRequestDAO.insert(r);
    }

    public ReportTable getHistory(Person user) {
        return reportDAO.householdHistory(householdOf(user));
    }
}
