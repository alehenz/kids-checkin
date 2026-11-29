package kidscheckin.dao.mysql;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import kidscheckin.dao.DataAccessException;
import kidscheckin.dao.WorkRequestDAO;
import kidscheckin.model.enums.CheckResult;
import kidscheckin.model.enums.InterviewOutcome;
import kidscheckin.model.enums.OrganizationType;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.enums.WorkRequestType;
import kidscheckin.model.workrequest.DisclosureRequest;
import kidscheckin.model.workrequest.InterviewRequest;
import kidscheckin.model.workrequest.PoliceCheckRequest;
import kidscheckin.model.workrequest.RemovalRequest;
import kidscheckin.model.workrequest.WorkRequest;
import kidscheckin.model.workrequest.WorkRequestFactory;

/**
 * Single-table inheritance mapping: every subclass lives in WORK_REQUEST, and
 * request_type tells WorkRequestFactory which subclass to build on the way out.
 */
public class MySqlWorkRequestDAO implements WorkRequestDAO {

    private static final String SELECT =
            "SELECT w.*, CONCAT(s.fname, ' ', s.lname) AS sender_name, o.name AS receiver_name, "
          + "CONCAT(a.fname, ' ', a.lname) AS assigned_name, CONCAT(sub.fname, ' ', sub.lname) AS subject_name, "
          + "COALESCE(CONCAT(tc.fname, ' ', tc.lname), CONCAT(tp.fname, ' ', tp.lname)) AS target_name "
          + "FROM work_request w "
          + "JOIN person s ON s.person_id = w.sender_id "
          + "JOIN organization o ON o.org_id = w.receiver_org_id "
          + "JOIN person sub ON sub.person_id = w.subject_id "
          + "LEFT JOIN person a ON a.person_id = w.assigned_to "
          + "LEFT JOIN child tc ON tc.child_id = w.target_child_id "
          + "LEFT JOIN person tp ON tp.person_id = w.target_person_id ";

    @Override
    public void insert(WorkRequest r) {
        String sql = "INSERT INTO work_request (request_type, status, sender_id, receiver_org_id, assigned_to, "
                   + "subject_id, related_request_id, message, resolution, check_result, fee_paid, org_code, "
                   + "scheduled_at, interview_outcome, created_at, target_child_id, target_person_id) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, r.getType().getDbValue());
            ps.setString(2, r.getStatus().getDbValue());
            ps.setInt(3, r.getSenderId());
            ps.setInt(4, r.getReceiverOrgId());
            JdbcUtil.setNullableInt(ps, 5, r.getAssignedTo());
            ps.setInt(6, r.getSubjectId());
            JdbcUtil.setNullableInt(ps, 7, relatedId(r));
            ps.setString(8, r.getMessage());
            ps.setString(9, r.getResolution());
            ps.setString(10, resultValue(r));
            ps.setString(11, r instanceof PoliceCheckRequest && ((PoliceCheckRequest) r).isFeePaid() ? "Y" : "N");
            ps.setString(12, r instanceof PoliceCheckRequest ? ((PoliceCheckRequest) r).getOrgCode() : null);
            setTime(ps, 13, r instanceof InterviewRequest ? ((InterviewRequest) r).getScheduledAt() : null);
            ps.setString(14, outcomeValue(r));
            setTime(ps, 15, r.getCreatedAt());
            JdbcUtil.setNullableInt(ps, 16, r instanceof RemovalRequest ? ((RemovalRequest) r).getTargetChildId() : null);
            JdbcUtil.setNullableInt(ps, 17, r instanceof RemovalRequest ? ((RemovalRequest) r).getTargetPersonId() : null);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                r.setRequestId(keys.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save work request", e);
        }
    }

    @Override
    public boolean update(WorkRequest r, WorkRequestStatus expectedStatus) {
        String sql = "UPDATE work_request SET status = ?, assigned_to = ?, resolution = ?, check_result = ?, "
                   + "scheduled_at = ?, interview_outcome = ?, updated_at = NOW(), resolved_at = ? "
                   + "WHERE request_id = ? AND status = ?";
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, r.getStatus().getDbValue());
            JdbcUtil.setNullableInt(ps, 2, r.getAssignedTo());
            ps.setString(3, r.getResolution());
            ps.setString(4, resultValue(r));
            setTime(ps, 5, r instanceof InterviewRequest ? ((InterviewRequest) r).getScheduledAt() : null);
            ps.setString(6, outcomeValue(r));
            setTime(ps, 7, r.getResolvedAt());
            ps.setInt(8, r.getRequestId());
            ps.setString(9, expectedStatus.getDbValue());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not update work request #" + r.getRequestId(), e);
        }
    }

    @Override
    public WorkRequest findById(int requestId) {
        List<WorkRequest> list = query(SELECT + "WHERE w.request_id = ?", String.valueOf(requestId));
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public List<WorkRequest> findByReceiverOrg(OrganizationType orgType) {
        return query(SELECT + "WHERE o.org_type = ? ORDER BY w.created_at DESC, w.request_id DESC",
                orgType.getDbValue());
    }

    @Override
    public List<WorkRequest> findBySubject(int personId) {
        return query(SELECT + "WHERE w.subject_id = ? ORDER BY w.created_at DESC, w.request_id DESC",
                String.valueOf(personId));
    }

    private List<WorkRequest> query(String sql, String param) {
        List<WorkRequest> result = new ArrayList<>();
        try (PreparedStatement ps = JdbcUtil.conn().prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load work requests", e);
        }
    }

    private WorkRequest map(ResultSet rs) throws SQLException {
        WorkRequest r = WorkRequestFactory.create(WorkRequestType.fromDb(rs.getString("request_type")));
        r.setRequestId(rs.getInt("request_id"));
        r.setStatus(WorkRequestStatus.fromDb(rs.getString("status")));
        r.setSenderId(rs.getInt("sender_id"));
        r.setSenderName(rs.getString("sender_name"));
        r.setReceiverOrgId(rs.getInt("receiver_org_id"));
        r.setReceiverOrgName(rs.getString("receiver_name"));
        r.setAssignedTo(JdbcUtil.getInteger(rs, "assigned_to"));
        r.setAssignedName(r.getAssignedTo() == null ? null : rs.getString("assigned_name"));
        r.setSubjectId(rs.getInt("subject_id"));
        r.setSubjectName(rs.getString("subject_name"));
        r.setMessage(rs.getString("message"));
        r.setResolution(rs.getString("resolution"));
        r.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
        r.setUpdatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("updated_at")));
        r.setResolvedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("resolved_at")));
        CheckResult result = CheckResult.fromDb(rs.getString("check_result"));
        if (r instanceof PoliceCheckRequest) {
            PoliceCheckRequest p = (PoliceCheckRequest) r;
            p.setFeePaid(JdbcUtil.yes(rs.getString("fee_paid")));
            p.setOrgCode(rs.getString("org_code"));
            p.setResult(result);
        } else if (r instanceof DisclosureRequest) {
            DisclosureRequest d = (DisclosureRequest) r;
            Integer related = JdbcUtil.getInteger(rs, "related_request_id");
            d.setPoliceCheckId(related == null ? 0 : related);
            d.setDisclosedResult(result);
        } else if (r instanceof RemovalRequest) {
            RemovalRequest rr = (RemovalRequest) r;
            rr.setTargetChildId(JdbcUtil.getInteger(rs, "target_child_id"));
            rr.setTargetPersonId(JdbcUtil.getInteger(rs, "target_person_id"));
            rr.setTargetName(rs.getString("target_name"));
        } else if (r instanceof InterviewRequest) {
            InterviewRequest i = (InterviewRequest) r;
            i.setScheduledAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("scheduled_at")));
            i.setOutcome(InterviewOutcome.fromDb(rs.getString("interview_outcome")));
        }
        return r;
    }

    private static Integer relatedId(WorkRequest r) {
        return r instanceof DisclosureRequest ? ((DisclosureRequest) r).getPoliceCheckId() : null;
    }

    private static String resultValue(WorkRequest r) {
        CheckResult c = null;
        if (r instanceof PoliceCheckRequest) {
            c = ((PoliceCheckRequest) r).getResult();
        } else if (r instanceof DisclosureRequest) {
            c = ((DisclosureRequest) r).getDisclosedResult();
        }
        return c == null ? null : c.getDbValue();
    }

    private static String outcomeValue(WorkRequest r) {
        if (r instanceof InterviewRequest && ((InterviewRequest) r).getOutcome() != null) {
            return ((InterviewRequest) r).getOutcome().getDbValue();
        }
        return null;
    }

    private static void setTime(PreparedStatement ps, int index, LocalDateTime t) throws SQLException {
        if (t == null) {
            ps.setNull(index, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(index, Timestamp.valueOf(t));
        }
    }
}
