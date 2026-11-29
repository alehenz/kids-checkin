package kidscheckin.dao.mysql;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.PersonDAO;
import kidscheckin.model.Person;
import kidscheckin.model.VolunteerProfile;
import kidscheckin.model.enums.ClearanceStatus;
import kidscheckin.model.enums.Role;

public class MySqlPersonDAO implements PersonDAO {

    @Override
    public Person findById(int personId) {
        String sql = "SELECT person_id, household_id, fname, lname, dob, email, phone, is_active, deactivation_reason "
                   + "FROM person WHERE person_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, personId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Person p = new Person(
                        rs.getInt("person_id"),
                        JdbcUtil.getInteger(rs, "household_id"),
                        rs.getString("fname"),
                        rs.getString("lname"),
                        JdbcUtil.toLocalDate(rs.getTimestamp("dob")),
                        rs.getString("email"),
                        rs.getString("phone"));
                p.setActive(JdbcUtil.yes(rs.getString("is_active")));
                p.setDeactivationReason(rs.getString("deactivation_reason"));
                loadRoles(p);
                loadVolunteerProfile(p);
                return p;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load person " + personId, e);
        }
    }

    @Override
    public String findPasswordHash(String username) {
        String sql = "SELECT password_hash FROM user_account WHERE UPPER(username) = UPPER(?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("password_hash") : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read account", e);
        }
    }

    @Override
    public Person findByUsername(String username) {
        String sql = "SELECT person_id FROM user_account WHERE UPPER(username) = UPPER(?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? findById(rs.getInt("person_id")) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read account", e);
        }
    }

    @Override
    public int insert(Person p) {
        String sql = "INSERT INTO person (household_id, fname, lname, dob, email, phone) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            JdbcUtil.setNullableInt(ps, 1, p.getHouseholdId());
            ps.setString(2, p.getFirstName());
            ps.setString(3, p.getLastName());
            if (p.getDob() == null) {
                ps.setNull(4, Types.DATE);
            } else {
                ps.setDate(4, Date.valueOf(p.getDob()));
            }
            ps.setString(5, p.getEmail());
            ps.setString(6, p.getPhone());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save person", e);
        }
    }

    @Override
    public void addRole(int personId, Role role) {
        String check = "SELECT COUNT(*) FROM person_role WHERE person_id = ? AND role = ?";
        // The role's organization comes from the Role enum, placing the person in the hierarchy.
        String sql = "INSERT INTO person_role (person_id, role, org_id) "
                   + "VALUES (?, ?, (SELECT org_id FROM organization WHERE org_type = ?))";
        try (PreparedStatement chk = JdbcUtil.conn().prepareStatement(check)) {
            chk.setInt(1, personId);
            chk.setString(2, role.getDbValue());
            try (ResultSet rs = chk.executeQuery()) {
                rs.next();
                if (rs.getInt(1) > 0) {
                    return; // already has the role
                }
            }
            try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
                ps.setInt(1, personId);
                ps.setString(2, role.getDbValue());
                ps.setString(3, role.getOrganizationType().getDbValue());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not add role", e);
        }
    }

    @Override
    public void insertAccount(int personId, String username, String passwordHash) {
        String sql = "INSERT INTO user_account (person_id, username, password_hash) VALUES (?, ?, ?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, personId);
            ps.setString(2, username);
            ps.setString(3, passwordHash);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not create login", e);
        }
    }

    @Override
    public boolean usernameExists(String username) {
        return findPasswordHash(username) != null;
    }

    @Override
    public boolean hasAccount(int personId) {
        String sql = "SELECT COUNT(*) FROM user_account WHERE person_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, personId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check login", e);
        }
    }

    @Override
    public void insertVolunteer(int personId) {
        String sql = "INSERT INTO volunteer (person_id, clearance_status) VALUES (?, ?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, personId);
            ps.setString(2, ClearanceStatus.PENDING.getDbValue());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not create volunteer record", e);
        }
    }

    @Override
    public void updateVolunteerStatus(int personId, ClearanceStatus status, LocalDate checkDate, Integer reviewedBy) {
        String sql = "UPDATE volunteer SET clearance_status = ?, check_date = ?, reviewed_by = ? "
                   + "WHERE person_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, status.getDbValue());
            if (checkDate == null) {
                ps.setNull(2, Types.DATE);
            } else {
                ps.setDate(2, Date.valueOf(checkDate));
            }
            JdbcUtil.setNullableInt(ps, 3, reviewedBy);
            ps.setInt(4, personId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update volunteer status", e);
        }
    }

    @Override
    public List<Person> findVolunteersByStatus(ClearanceStatus status) {
        return findIds("SELECT v.person_id FROM volunteer v JOIN person p ON p.person_id = v.person_id "
                + "WHERE v.clearance_status = ? ORDER BY p.lname, p.fname", status.getDbValue());
    }

    @Override
    public List<Person> findByRole(Role role) {
        return findIds("SELECT p.person_id FROM person p JOIN person_role r ON r.person_id = p.person_id "
                + "WHERE r.role = ? ORDER BY p.lname, p.fname", role.getDbValue());
    }

    @Override
    public List<Person> searchAdults(String term) {
        String pattern = term.trim().toUpperCase() + "%";
        return findIds("SELECT person_id FROM person WHERE UPPER(fname) LIKE ? OR UPPER(lname) LIKE ? "
                + "ORDER BY lname, fname", pattern, pattern);
    }

    @Override
    public List<Person> findByHousehold(int householdId) {
        return findIds("SELECT person_id FROM person WHERE household_id = ? AND is_active = 'Y' ORDER BY person_id",
                String.valueOf(householdId));
    }

    @Override
    public List<Person> findAllByHousehold(int householdId) {
        return findIds("SELECT person_id FROM person WHERE household_id = ? ORDER BY is_active DESC, person_id",
                String.valueOf(householdId));
    }

    @Override
    public void deactivate(int personId, int deactivatedBy, String reason) {
        String sql = "UPDATE person SET is_active = 'N', deactivated_by = ?, deactivated_at = NOW(), "
                   + "deactivation_reason = ? WHERE person_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, deactivatedBy);
            ps.setString(2, reason);
            ps.setInt(3, personId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not deactivate person", e);
        }
    }

    @Override
    public void reactivate(int personId) {
        try {
            JdbcUtil.execute("UPDATE person SET is_active = 'Y', deactivated_by = NULL, deactivated_at = NULL, "
                    + "deactivation_reason = NULL WHERE person_id = ?", personId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not reactivate person", e);
        }
    }

    @Override
    public void delete(int personId) {
        try {
            JdbcUtil.execute("DELETE FROM person_role WHERE person_id = ?", personId);
            JdbcUtil.execute("DELETE FROM user_account WHERE person_id = ?", personId);
            JdbcUtil.execute("DELETE FROM person WHERE person_id = ?", personId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete person", e);
        }
    }

    @Override
    public int countHistory(int personId) {
        try {
            return JdbcUtil.count("SELECT (SELECT COUNT(*) FROM child WHERE entered_by = ?) "
                    + "+ (SELECT COUNT(*) FROM volunteer WHERE person_id = ? OR reviewed_by = ?) "
                    + "+ (SELECT COUNT(*) FROM attendance WHERE checkin_volunteer_id = ? OR checkout_volunteer_id = ? "
                    + "   OR override_approver_id = ? OR cancelled_by = ?) "
                    + "+ (SELECT COUNT(*) FROM incident WHERE reported_by = ?) "
                    + "+ (SELECT COUNT(*) FROM work_request WHERE sender_id = ? OR subject_id = ? OR assigned_to = ? "
                    + "   OR target_person_id = ?) "
                    + "+ (SELECT COUNT(*) FROM person WHERE deactivated_by = ?) "
                    + "+ (SELECT COUNT(*) FROM child WHERE deactivated_by = ?)",
                    personId, personId, personId, personId, personId, personId, personId, personId,
                    personId, personId, personId, personId, personId, personId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not check person history", e);
        }
    }

    @Override
    public void moveToHousehold(int fromHouseholdId, int toHouseholdId) {
        try {
            JdbcUtil.execute("UPDATE person SET household_id = ? WHERE household_id = ?", toHouseholdId, fromHouseholdId);
        } catch (SQLException e) {
            throw new DataAccessException("Could not move guardians", e);
        }
    }

    @Override
    public Person findUnclaimedGuardian(String lastName, String phoneDigits) {
        String sql = "SELECT p.person_id FROM person p "
                   + "JOIN person_role r ON r.person_id = p.person_id AND r.role = 'Guardian' "
                   + "WHERE UPPER(p.lname) = UPPER(?) "
                   + "AND REGEXP_REPLACE(p.phone, '[^0-9]', '') = ? "
                   + "AND NOT EXISTS (SELECT 1 FROM user_account u WHERE u.person_id = p.person_id)";
        List<Person> found = findIds(sql, lastName.trim(), phoneDigits);
        return found.isEmpty() ? null : found.get(0);
    }

    /** Runs a query returning person_id values (string parameters) and loads each person. */
    private List<Person> findIds(String sql, String... params) {
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load people", e);
        }
        List<Person> result = new ArrayList<>();
        for (int id : ids) {
            result.add(findById(id));
        }
        return result;
    }

    private void loadRoles(Person p) throws SQLException {
        String sql = "SELECT role FROM person_role WHERE person_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, p.getPersonId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    p.addRole(Role.fromDb(rs.getString("role")));
                }
            }
        }
    }

    private void loadVolunteerProfile(Person p) throws SQLException {
        String sql = "SELECT clearance_status, check_date, reviewed_by "
                   + "FROM volunteer WHERE person_id = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, p.getPersonId());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p.setVolunteerProfile(new VolunteerProfile(
                            ClearanceStatus.fromDb(rs.getString("clearance_status")),
                            JdbcUtil.toLocalDate(rs.getTimestamp("check_date")),
                            JdbcUtil.getInteger(rs, "reviewed_by")));
                }
            }
        }
    }
}
