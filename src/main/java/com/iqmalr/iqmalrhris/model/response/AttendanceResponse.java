package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.entity.Attendance;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

public record AttendanceResponse(
        UUID id, UUID employeeId,
        OffsetDateTime checkInAt, double checkInLatitude, double checkInLongitude, double checkInAccuracyMeters, UUID checkInLocationId,
        OffsetDateTime checkOutAt, Double checkOutLatitude, Double checkOutLongitude, Double checkOutAccuracyMeters, Boolean checkOutInOffice, boolean autoClosed) {
    public static AttendanceResponse from(Attendance a) {
        return new AttendanceResponse(a.getId(), a.getEmployeeId(),
                zoned(a.getCheckInAt()), a.getCheckInLatitude(), a.getCheckInLongitude(), a.getCheckInAccuracyMeters(), a.getCheckInLocationId(),
                zoned(a.getCheckOutAt()), a.getCheckOutLatitude(), a.getCheckOutLongitude(), a.getCheckOutAccuracyMeters(), a.getCheckOutInOffice(), a.isAutoClosed());
    }

    static OffsetDateTime zoned(LocalDateTime t) {
        return t == null ? null : t.atZone(ZoneId.of(Constant.ZONE_ID)).toOffsetDateTime();
    }
}
