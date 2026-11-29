package kidscheckin.dao;

import java.time.LocalDate;
import java.util.List;
import kidscheckin.model.Person;
import kidscheckin.model.enums.ClearanceStatus;
import kidscheckin.model.enums.Role;

public interface PersonDAO {

    /** Person with roles and volunteer profile loaded, or null if not found. */
    Person findById(int personId);

    /** Stored password hash for a username, or null if the username does not exist. */
    String findPasswordHash(String username);

    /** Person linked to a username, with roles and volunteer profile loaded. */
    Person findByUsername(String username);

    /** Inserts the person and returns the generated person_id. */
    int insert(Person person);

    void addRole(int personId, Role role);

    void insertAccount(int personId, String username, String passwordHash);

    boolean usernameExists(String username);

    boolean hasAccount(int personId);

    /** Creates the VOLUNTEER row with Pending clearance. */
    void insertVolunteer(int personId);

    void updateVolunteerStatus(int personId, ClearanceStatus status, LocalDate checkDate, Integer reviewedBy);

    List<Person> findVolunteersByStatus(ClearanceStatus status);

    List<Person> findByRole(Role role);

    /** Adults whose first or last name starts with the term. */
    List<Person> searchAdults(String term);

    /** ACTIVE people in a household: who can log in, be contacted, and pick up. */
    List<Person> findByHousehold(int householdId);

    /** Everyone in a household, including deactivated people (pastor view). */
    List<Person> findAllByHousehold(int householdId);

    void deactivate(int personId, int deactivatedBy, String reason);

    void reactivate(int personId);

    /** Permanent delete of a person with no history (roles and login are removed too). */
    void delete(int personId);

    /** References that make a permanent delete impossible (children entered, attendance, requests...). */
    int countHistory(int personId);

    void moveToHousehold(int fromHouseholdId, int toHouseholdId);

    /** A guardian registered at the counter who has no login yet, matched by last name and phone. */
    Person findUnclaimedGuardian(String lastName, String phone);
}
