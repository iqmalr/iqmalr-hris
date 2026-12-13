package com.iqmalr.iqmalrhris.entity;

import com.iqmalr.iqmalrhris.constant.DbBash;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Entity
@Table(name = DbBash.TRACK_POINT)
@NoArgsConstructor
public class TrackPoint {
    @Id
    private UUID id;
    private UUID tenantId;
    private UUID employeeId;
    private UUID attendanceId;
    private UUID pointId;
    private LocalDateTime recordedAt;
    private double latitude;
    private double longitude;
    private double accuracyMeters;
    private LocalDateTime createdAt;
}
