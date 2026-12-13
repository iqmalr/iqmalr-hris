package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.constant.LeaveStatus;
import com.iqmalr.iqmalrhris.entity.LeaveRequest;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record LeaveResponse(
        UUID id, UUID employeeId, UUID leaveTypeId, LocalDate startDate, LocalDate endDate, int days,
        String reason, String documentNote, LeaveStatus status, OffsetDateTime decidedAt, String decisionNote) {
    public static LeaveResponse from(LeaveRequest l) {
        return new LeaveResponse(l.getId(), l.getEmployeeId(), l.getLeaveTypeId(), l.getStartDate(), l.getEndDate(), l.getDays(),
                l.getReason(), l.getDocumentNote(), l.getStatus(), AttendanceResponse.zoned(l.getDecidedAt()), l.getDecisionNote());
    }
}
