package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.constant.AnomalyType;
import com.iqmalr.iqmalrhris.entity.Anomaly;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AnomalyResponse(UUID id, UUID employeeId, AnomalyType type, OffsetDateTime recordedAt, Double speedKmh) {
    public static AnomalyResponse from(Anomaly a) {
        return new AnomalyResponse(a.getId(), a.getEmployeeId(), a.getType(), AttendanceResponse.zoned(a.getRecordedAt()), a.getSpeedKmh());
    }
}
