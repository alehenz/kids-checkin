package kidscheckin.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import kidscheckin.model.enums.ServiceStatus;

public class Service {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("EEE MMM d, h:mm a");

    private int serviceId;
    private String name;
    private LocalDateTime start;
    private ServiceStatus status;

    public Service(int serviceId, String name, LocalDateTime start, ServiceStatus status) {
        this.serviceId = serviceId;
        this.name = name;
        this.start = start;
        this.status = status;
    }

    public boolean isOpen() {
        return status == ServiceStatus.OPEN;
    }

    public int getServiceId() { return serviceId; }
    public String getName() { return name; }
    public LocalDateTime getStart() { return start; }
    public ServiceStatus getStatus() { return status; }

    @Override
    public String toString() {
        return name + " (" + start.format(FMT) + ")";
    }
}
