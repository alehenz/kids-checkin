package kidscheckin.dao;

import kidscheckin.model.Incident;

public interface IncidentDAO {

    /** Inserts and sets the generated incident_id on the object. */
    void insert(Incident incident);
}
