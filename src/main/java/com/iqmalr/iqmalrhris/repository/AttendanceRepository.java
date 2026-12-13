package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.entity.Attendance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, UUID> {
    Optional<Attendance> findByEmployeeIdAndCheckOutAtIsNull(UUID employeeId);

    @Query("select a from Attendance a where a.employeeId = :employeeId and a.checkInAt <= :to and (a.checkOutAt is null or a.checkOutAt >= :from)")
    List<Attendance> overlapping(@Param("employeeId") UUID employeeId, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select a from Attendance a where a.tenantId = :tenantId and a.checkInAt >= :from and a.checkInAt < :to")
    Page<Attendance> search(@Param("tenantId") UUID tenantId, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    @Query("select a from Attendance a where a.tenantId = :tenantId and a.employeeId in :employeeIds and a.checkInAt >= :from and a.checkInAt < :to")
    Page<Attendance> searchByEmployees(@Param("tenantId") UUID tenantId, @Param("employeeIds") Collection<UUID> employeeIds,
                                       @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);
}
