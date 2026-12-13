package com.iqmalr.iqmalrhris.entity;

import com.iqmalr.iqmalrhris.constant.AnomalyType;
import com.iqmalr.iqmalrhris.constant.DbBash;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Entity
@Table(name = DbBash.ANOMALY)
@NoArgsConstructor
public class Anomaly {
    @Id
    private UUID id;
    private UUID tenantId;
    private UUID employeeId;
    private UUID trackPointId;
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private AnomalyType type;
    private LocalDateTime recordedAt;
    private Double speedKmh;
    private LocalDateTime createdAt;
}
