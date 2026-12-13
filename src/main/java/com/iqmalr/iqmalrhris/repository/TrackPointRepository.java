package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.entity.TrackPoint;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface TrackPointRepository extends JpaRepository<TrackPoint, UUID> {
    @Query("select p from TrackPoint p where p.tenantId = :tenantId and p.employeeId = :employeeId and p.recordedAt >= :from and p.recordedAt < :to")
    Page<TrackPoint> route(@Param("tenantId") UUID tenantId, @Param("employeeId") UUID employeeId,
                           @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    @Query(value = "SELECT DISTINCT ON (employee_id) * FROM t_track_point WHERE tenant_id = :tenantId AND recorded_at >= :since ORDER BY employee_id, recorded_at DESC", nativeQuery = true)
    List<TrackPoint> latestForTenant(@Param("tenantId") UUID tenantId, @Param("since") LocalDateTime since);

    @Query(value = "SELECT DISTINCT ON (employee_id) * FROM t_track_point WHERE tenant_id = :tenantId AND employee_id IN (:employeeIds) AND recorded_at >= :since ORDER BY employee_id, recorded_at DESC", nativeQuery = true)
    List<TrackPoint> latestForEmployees(@Param("tenantId") UUID tenantId, @Param("employeeIds") Collection<UUID> employeeIds, @Param("since") LocalDateTime since);
}
