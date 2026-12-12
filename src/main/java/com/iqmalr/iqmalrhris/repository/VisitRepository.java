package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.entity.Visit;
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
public interface VisitRepository extends JpaRepository<Visit, UUID> {
    Optional<Visit> findByIdAndTenantId(UUID id, UUID tenantId);

    @Query("select v from Visit v where v.tenantId = :tenantId and v.plannedDate >= :from and v.plannedDate <= :to")
    Page<Visit> search(@Param("tenantId") UUID tenantId, @Param("from") LocalDate from, @Param("to") LocalDate to, Pageable pageable);

    @Query("select v from Visit v where v.tenantId = :tenantId and v.employeeId in :employeeIds and v.plannedDate >= :from and v.plannedDate <= :to")
    Page<Visit> searchByEmployees(@Param("tenantId") UUID tenantId, @Param("employeeIds") Collection<UUID> employeeIds,
                                  @Param("from") LocalDate from, @Param("to") LocalDate to, Pageable pageable);
}
