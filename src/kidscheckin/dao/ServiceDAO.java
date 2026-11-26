package kidscheckin.dao;

import java.time.LocalDateTime;
import java.util.List;
import kidscheckin.model.Service;
import kidscheckin.model.enums.ServiceStatus;

public interface ServiceDAO {

    List<Service> findOpen();

    Service findById(int serviceId);

    /** Services starting on or after the given date-time, any status. */
    List<Service> findFrom(LocalDateTime from);

    /** Inserts a Scheduled service and returns the generated service_id. */
    int insert(String name, LocalDateTime start);

    void updateStatus(int serviceId, ServiceStatus status);
}
