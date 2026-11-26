package kidscheckin.dao;

import kidscheckin.model.ReportTable;

/** Read-only queries for reports and history. No writes here. */
public interface ReportDAO {

    /** Per room: checked in now, checked out, cancelled, overrides, total. */
    ReportTable roomSummary(int serviceId);

    ReportTable incidents(int serviceId);

    ReportTable overrides(int serviceId);

    /** Children attending for the first time at this service. */
    ReportTable firstTimeChildren(int serviceId);

    /** Room roster audit: volunteers on duty for a service. */
    ReportTable volunteersOnDuty(int serviceId);

    /** A family's check-in history across all services, newest first. */
    ReportTable householdHistory(int householdId);
}
