package kidscheckin.model;

import kidscheckin.model.enums.CodeStatus;

/** One check-in code per household per service, shared by all siblings. */
public class HouseholdCode {
    private int codeId;
    private int householdId;
    private int serviceId;
    private String code;
    private CodeStatus status;

    public HouseholdCode(int codeId, int householdId, int serviceId, String code, CodeStatus status) {
        this.codeId = codeId;
        this.householdId = householdId;
        this.serviceId = serviceId;
        this.code = code;
        this.status = status;
    }

    public boolean isActive() {
        return status == CodeStatus.ACTIVE;
    }

    public int getCodeId() { return codeId; }
    public int getHouseholdId() { return householdId; }
    public int getServiceId() { return serviceId; }
    public String getCode() { return code; }
    public CodeStatus getStatus() { return status; }
    public void setStatus(CodeStatus status) { this.status = status; }
}
