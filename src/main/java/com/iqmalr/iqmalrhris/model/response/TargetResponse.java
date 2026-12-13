package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.entity.Target;

import java.time.YearMonth;
import java.util.UUID;

public record TargetResponse(UUID employeeId, YearMonth month, int visits) {
    public static TargetResponse from(Target t) {
        return new TargetResponse(t.getEmployeeId(), YearMonth.from(t.getMonth()), t.getVisitsTarget());
    }
}
