package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.constant.LeaveStatus;
import com.iqmalr.iqmalrhris.entity.LeaveRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, UUID> {
    Optional<LeaveRequest> findByIdAndTenantId(UUID id, UUID tenantId);

    @Query("select count(l) > 0 from LeaveRequest l where l.employeeId = :employeeId and l.status in :statuses and l.startDate <= :end and l.endDate >= :start")
    boolean existsOverlap(@Param("employeeId") UUID employeeId, @Param("statuses") Collection<LeaveStatus> statuses,
                          @Param("start") LocalDate start, @Param("end") LocalDate end);

    @Query("select coalesce(sum(l.days), 0) from LeaveRequest l where l.employeeId = :employeeId and l.leaveTypeId = :leaveTypeId "
            + "and l.status in :statuses and l.startDate >= :from and l.startDate < :to")
    long usedDays(@Param("employeeId") UUID employeeId, @Param("leaveTypeId") UUID leaveTypeId, @Param("statuses") Collection<LeaveStatus> statuses,
                  @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select l from LeaveRequest l where l.tenantId = :tenantId and (:status is null or l.status = :status)")
    Page<LeaveRequest> search(@Param("tenantId") UUID tenantId, @Param("status") LeaveStatus status, Pageable pageable);

    @Query("select l from LeaveRequest l where l.tenantId = :tenantId and l.employeeId in :employeeIds and (:status is null or l.status = :status)")
    Page<LeaveRequest> searchByEmployees(@Param("tenantId") UUID tenantId, @Param("employeeIds") Collection<UUID> employeeIds,
                                         @Param("status") LeaveStatus status, Pageable pageable);
}
