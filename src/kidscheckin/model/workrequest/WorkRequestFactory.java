package kidscheckin.model.workrequest;

import kidscheckin.model.enums.WorkRequestType;

/** Factory: builds the right subclass for a request_type read from the database. */
public final class WorkRequestFactory {

    private WorkRequestFactory() { }

    public static WorkRequest create(WorkRequestType type) {
        switch (type) {
            case VOLUNTEER_APPLICATION: return new VolunteerApplicationRequest();
            case POLICE_CHECK: return new PoliceCheckRequest();
            case DISCLOSURE: return new DisclosureRequest();
            case INTERVIEW: return new InterviewRequest();
            case REMOVAL_REQUEST: return new RemovalRequest();
            default: throw new IllegalArgumentException("Unknown work request type: " + type);
        }
    }
}
