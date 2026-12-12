package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, UUID> {
    Optional<Employee> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Employee> findByUserId(UUID userId);

    Page<Employee> findByTenantId(UUID tenantId, Pageable pageable);

    @Query("select e.id from Employee e where e.tenantId = :tenantId and e.teamId in :teamIds")
    List<UUID> findIdsByTeamIds(@Param("tenantId") UUID tenantId, @Param("teamIds") Collection<UUID> teamIds);

    Page<Employee> findByTenantIdAndTeamIdIn(UUID tenantId, Collection<UUID> teamIds, Pageable pageable);
}
