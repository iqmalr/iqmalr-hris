package com.iqmalr.iqmalrhris.entity;

import com.iqmalr.iqmalrhris.constant.DbBash;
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
@Table(name = DbBash.TARGET)
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Target {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false)
    private UUID tenantId;
    @Column(nullable = false)
    private UUID employeeId;
    @Column(nullable = false)
    private LocalDate month;
    @Column(nullable = false)
    private int visitsTarget;
    @CreationTimestamp
    private LocalDateTime createdAt;
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
