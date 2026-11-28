package kidscheckin.dao;

import java.util.List;
import kidscheckin.model.enums.OrganizationType;
import kidscheckin.model.enums.WorkRequestStatus;
import kidscheckin.model.workrequest.WorkRequest;

public interface WorkRequestDAO {

    /** Inserts any subclass and sets the generated request_id on it. */
    void insert(WorkRequest request);

    /**
     * Saves status and processing fields, but only if the row is still in expectedStatus,
     * so two people cannot process the same request at once. Returns false if it was not.
     */
    boolean update(WorkRequest request, WorkRequestStatus expectedStatus);

    WorkRequest findById(int requestId);

    /** The organization's work queue, newest first. */
    List<WorkRequest> findByReceiverOrg(OrganizationType orgType);

    /** Every request about one person, newest first. */
    List<WorkRequest> findBySubject(int personId);
}
