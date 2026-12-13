package com.iqmalr.iqmalrhris.model.response;

import java.util.UUID;

public record ReportRowResponse(
        UUID employeeId, String code, String fullName,
        long daysPresent, long workedMinutes,
        long visitsTotal, long visitsCompleted, long visitsCancelled, long visitsOpen,
        Long visitsTarget, Integer achievementPercent, long leaveDays) {
}
