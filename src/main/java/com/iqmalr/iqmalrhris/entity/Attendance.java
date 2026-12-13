package com.iqmalr.iqmalrhris.entity;

import com.iqmalr.iqmalrhris.constant.DbBash;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Setter
@Getter
@Entity
@Table(name = DbBash.ATTENDANCE)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Attendance {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false)
    private UUID tenantId;
    @Column(nullable = false)
    private UUID employeeId;
    @Column(nullable = false)
    private LocalDateTime checkInAt;
    @Column(nullable = false)
    private double checkInLatitude;
    @Column(nullable = false)
    private double checkInLongitude;
    @Column(nullable = false)
    private double checkInAccuracyMeters;
    @Column(nullable = false)
    private UUID checkInLocationId;
    private LocalDateTime checkOutAt;
    private Double checkOutLatitude;
    private Double checkOutLongitude;
    private Double checkOutAccuracyMeters;
    private Boolean checkOutInOffice;
    @Column(nullable = false)
    private boolean autoClosed;
    @CreationTimestamp
    private LocalDateTime createdAt;
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
