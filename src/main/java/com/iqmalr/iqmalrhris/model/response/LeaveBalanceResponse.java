package com.iqmalr.iqmalrhris.model.response;

import java.time.LocalDate;
import java.util.UUID;

public record LeaveBalanceResponse(
        UUID leaveTypeId, String name, boolean eligible, LocalDate periodStart, LocalDate periodEnd,
        int quotaDays, long usedDays, long remainingDays) {
}
