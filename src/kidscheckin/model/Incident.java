package kidscheckin.model;

import java.time.LocalDateTime;

public class Incident {
    private int incidentId;
    private int serviceId;
    private Integer roomId;
    private Integer childId;
    private int reportedBy;
    private String type;
    private String description;
    private LocalDateTime reportedAt;

    public Incident(int incidentId, int serviceId, Integer roomId, Integer childId,
                    int reportedBy, String type, String description, LocalDateTime reportedAt) {
        this.incidentId = incidentId;
        this.serviceId = serviceId;
        this.roomId = roomId;
        this.childId = childId;
        this.reportedBy = reportedBy;
        this.type = type;
        this.description = description;
        this.reportedAt = reportedAt;
    }

    public int getIncidentId() { return incidentId; }
    public void setIncidentId(int id) { this.incidentId = id; }
    public int getServiceId() { return serviceId; }
    public Integer getRoomId() { return roomId; }
    public Integer getChildId() { return childId; }
    public int getReportedBy() { return reportedBy; }
    public String getType() { return type; }
    public String getDescription() { return description; }
    public LocalDateTime getReportedAt() { return reportedAt; }
}
