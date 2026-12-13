package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.entity.TrackPoint;

import java.time.OffsetDateTime;
import java.util.UUID;

public record TrackPointResponse(UUID employeeId, OffsetDateTime recordedAt, double latitude, double longitude, double accuracyMeters) {
    public static TrackPointResponse from(TrackPoint p) {
        return new TrackPointResponse(p.getEmployeeId(), AttendanceResponse.zoned(p.getRecordedAt()), p.getLatitude(), p.getLongitude(), p.getAccuracyMeters());
    }
}
