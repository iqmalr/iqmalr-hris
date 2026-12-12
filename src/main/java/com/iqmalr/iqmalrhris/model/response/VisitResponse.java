package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.entity.Visit;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record VisitResponse(
        UUID id, UUID employeeId, UUID locationId, LocalDate plannedDate, String status,
        OffsetDateTime checkInAt, Double checkInLatitude, Double checkInLongitude, Double checkInAccuracyMeters,
        OffsetDateTime completedAt, String notes) {
    public static VisitResponse from(Visit v) {
        return new VisitResponse(v.getId(), v.getEmployeeId(), v.getLocationId(), v.getPlannedDate(), v.getStatus().name(),
                AttendanceResponse.zoned(v.getCheckInAt()), v.getCheckInLatitude(), v.getCheckInLongitude(), v.getCheckInAccuracyMeters(),
                AttendanceResponse.zoned(v.getCompletedAt()), v.getNotes());
    }
}
