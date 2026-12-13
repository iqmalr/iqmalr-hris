package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.entity.Target;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TargetRepository extends JpaRepository<Target, UUID> {
    Optional<Target> findByTenantIdAndEmployeeIdAndMonth(UUID tenantId, UUID employeeId, LocalDate month);
}
