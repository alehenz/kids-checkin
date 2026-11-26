package kidscheckin.dao.oracle;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.ReportDAO;
import kidscheckin.model.ReportTable;

/** Read-only reporting queries. ATTENDANCE is the fact table; everything else is a dimension. */
public class OracleReportDAO implements ReportDAO {

    @Override
    public ReportTable roomSummary(int serviceId) {
        String sql = "SELECT r.name AS \"Room\", r.capacity AS \"Capacity\", "
                   + "SUM(CASE WHEN a.status = 'Checked In' THEN 1 ELSE 0 END) AS \"In now\", "
                   + "SUM(CASE WHEN a.status = 'Checked Out' THEN 1 ELSE 0 END) AS \"Checked out\", "
                   + "SUM(CASE WHEN a.status = 'Cancelled' THEN 1 ELSE 0 END) AS \"Cancelled\", "
                   + "SUM(CASE WHEN a.override_flag = 'Y' THEN 1 ELSE 0 END) AS \"Overrides\", "
                   + "SUM(CASE WHEN a.status <> 'Cancelled' THEN 1 ELSE 0 END) AS \"Attended\" "
                   + "FROM room r "
                   + "LEFT JOIN attendance a ON a.room_id = r.room_id "
                   + "  AND a.code_id IN (SELECT code_id FROM household_code WHERE service_id = ?) "
                   + "GROUP BY r.name, r.capacity, r.min_age ORDER BY r.min_age";
        return query(sql, serviceId);
    }

    @Override
    public ReportTable incidents(int serviceId) {
        String sql = "SELECT TO_CHAR(i.reported_at, 'HH24:MI') AS \"Time\", i.type AS \"Type\", "
                   + "NVL(r.name, '-') AS \"Room\", NVL(c.fname || ' ' || c.lname, '-') AS \"Child\", "
                   + "p.fname || ' ' || p.lname AS \"Reported by\", i.description AS \"Description\" "
                   + "FROM incident i "
                   + "JOIN person p ON p.person_id = i.reported_by "
                   + "LEFT JOIN room r ON r.room_id = i.room_id "
                   + "LEFT JOIN child c ON c.child_id = i.child_id "
                   + "WHERE i.service_id = ? ORDER BY i.reported_at";
        return query(sql, serviceId);
    }

    @Override
    public ReportTable overrides(int serviceId) {
        String sql = "SELECT TO_CHAR(a.checkout_time, 'HH24:MI') AS \"Time\", "
                   + "c.fname || ' ' || c.lname AS \"Child\", a.released_to AS \"Released to\", "
                   + "v.fname || ' ' || v.lname AS \"Volunteer\", ap.fname || ' ' || ap.lname AS \"Approved by\", "
                   + "a.override_note AS \"Note\" "
                   + "FROM attendance a "
                   + "JOIN household_code hc ON hc.code_id = a.code_id "
                   + "JOIN child c ON c.child_id = a.child_id "
                   + "JOIN person v ON v.person_id = a.checkout_volunteer_id "
                   + "JOIN person ap ON ap.person_id = a.override_approver_id "
                   + "WHERE hc.service_id = ? AND a.override_flag = 'Y' ORDER BY a.checkout_time";
        return query(sql, serviceId);
    }

    @Override
    public ReportTable firstTimeChildren(int serviceId) {
        // A child is first-time if no earlier service has a non-cancelled attendance for them.
        String sql = "SELECT c.fname || ' ' || c.lname AS \"Child\", h.household_name AS \"Family\", "
                   + "r.name AS \"Room\" "
                   + "FROM attendance a "
                   + "JOIN household_code hc ON hc.code_id = a.code_id "
                   + "JOIN service s ON s.service_id = hc.service_id "
                   + "JOIN child c ON c.child_id = a.child_id "
                   + "JOIN household h ON h.household_id = c.household_id "
                   + "JOIN room r ON r.room_id = a.room_id "
                   + "WHERE hc.service_id = ? AND a.status <> 'Cancelled' "
                   + "AND NOT EXISTS (SELECT 1 FROM attendance a2 "
                   + "  JOIN household_code hc2 ON hc2.code_id = a2.code_id "
                   + "  JOIN service s2 ON s2.service_id = hc2.service_id "
                   + "  WHERE a2.child_id = a.child_id AND a2.status <> 'Cancelled' "
                   + "  AND s2.start_datetime < s.start_datetime) "
                   + "ORDER BY h.household_name";
        return query(sql, serviceId);
    }

    @Override
    public ReportTable volunteersOnDuty(int serviceId) {
        String sql = "SELECT p.fname || ' ' || p.lname AS \"Volunteer\", va.duty AS \"Duty\", "
                   + "NVL(r.name, '-') AS \"Room\", TO_CHAR(va.checkin_time, 'HH24:MI') AS \"Checked in\" "
                   + "FROM volunteer_attendance va "
                   + "JOIN person p ON p.person_id = va.person_id "
                   + "LEFT JOIN room r ON r.room_id = va.room_id "
                   + "WHERE va.service_id = ? ORDER BY va.duty, r.name, p.fname";
        return query(sql, serviceId);
    }

    @Override
    public ReportTable householdHistory(int householdId) {
        String sql = "SELECT TO_CHAR(s.start_datetime, 'YYYY-MM-DD HH24:MI') AS \"Service date\", "
                   + "s.name AS \"Service\", c.fname AS \"Child\", r.name AS \"Room\", "
                   + "TO_CHAR(a.checkin_time, 'HH24:MI') AS \"In\", "
                   + "NVL(TO_CHAR(a.checkout_time, 'HH24:MI'), '-') AS \"Out\", a.status AS \"Status\" "
                   + "FROM attendance a "
                   + "JOIN household_code hc ON hc.code_id = a.code_id "
                   + "JOIN service s ON s.service_id = hc.service_id "
                   + "JOIN child c ON c.child_id = a.child_id "
                   + "JOIN room r ON r.room_id = a.room_id "
                   + "WHERE hc.household_id = ? AND a.status <> 'Cancelled' "
                   + "ORDER BY s.start_datetime DESC, c.fname";
        return query(sql, householdId);
    }

    /** Runs a query with one integer parameter; column labels become table headers. */
    private ReportTable query(String sql, int param) {
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                String[] cols = new String[md.getColumnCount()];
                for (int i = 0; i < cols.length; i++) {
                    cols[i] = md.getColumnLabel(i + 1);
                }
                ReportTable table = new ReportTable(cols);
                while (rs.next()) {
                    Object[] row = new Object[cols.length];
                    for (int i = 0; i < cols.length; i++) {
                        row[i] = rs.getObject(i + 1);
                    }
                    table.addRow(row);
                }
                return table;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Report query failed", e);
        }
    }
}
