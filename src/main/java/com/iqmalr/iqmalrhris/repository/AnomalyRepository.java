package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.entity.Anomaly;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.UUID;

@Repository
public interface AnomalyRepository extends JpaRepository<Anomaly, UUID> {
    @Query("select a from Anomaly a where a.tenantId = :tenantId and a.recordedAt >= :from and a.recordedAt < :to")
    Page<Anomaly> search(@Param("tenantId") UUID tenantId, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    @Query("select a from Anomaly a where a.tenantId = :tenantId and a.employeeId in :employeeIds and a.recordedAt >= :from and a.recordedAt < :to")
    Page<Anomaly> searchByEmployees(@Param("tenantId") UUID tenantId, @Param("employeeIds") Collection<UUID> employeeIds,
                                    @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);
}
