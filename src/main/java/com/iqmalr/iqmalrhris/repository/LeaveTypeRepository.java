package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.entity.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LeaveTypeRepository extends JpaRepository<LeaveType, UUID> {
    List<LeaveType> findByTenantIdOrderByName(UUID tenantId);

    Optional<LeaveType> findByIdAndTenantId(UUID id, UUID tenantId);
}
