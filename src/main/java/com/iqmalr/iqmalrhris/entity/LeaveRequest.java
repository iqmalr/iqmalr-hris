package com.iqmalr.iqmalrhris.entity;

import com.iqmalr.iqmalrhris.constant.DbBash;
import com.iqmalr.iqmalrhris.constant.LeaveStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Setter
@Getter
@Entity
@Table(name = DbBash.LEAVE_REQUEST)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LeaveRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false)
    private UUID tenantId;
    @Column(nullable = false)
    private UUID employeeId;
    @Column(nullable = false)
    private UUID leaveTypeId;
    @Column(nullable = false)
    private LocalDate startDate;
    @Column(nullable = false)
    private LocalDate endDate;
    @Column(nullable = false)
    private int days;
    @Column(length = 500)
    private String reason;
    @Column(length = 200)
    private String documentNote;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaveStatus status;
    private UUID decidedBy;
    private LocalDateTime decidedAt;
    @Column(length = 500)
    private String decisionNote;
    @CreationTimestamp
    private LocalDateTime createdAt;
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
