package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.entity.LeaveType;

import java.util.UUID;

public record LeaveTypeResponse(UUID id, String name, Integer annualQuotaDays, Integer maxDaysPerRequest, boolean requiresDocument) {
    public static LeaveTypeResponse from(LeaveType t) {
        return new LeaveTypeResponse(t.getId(), t.getName(), t.getAnnualQuotaDays(), t.getMaxDaysPerRequest(), t.isRequiresDocument());
    }
}
