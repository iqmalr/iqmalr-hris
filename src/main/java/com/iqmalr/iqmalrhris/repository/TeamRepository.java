package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.entity.Team;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TeamRepository extends JpaRepository<Team, UUID> {
    Optional<Team> findByIdAndTenantId(UUID id, UUID tenantId);

    Page<Team> findByTenantId(UUID tenantId, Pageable pageable);

    Page<Team> findByTenantIdAndManagerId(UUID tenantId, UUID managerId, Pageable pageable);

    boolean existsByManagerId(UUID managerId);

    @Query("select t.id from Team t where t.tenantId = :tenantId and t.managerId = :managerId")
    List<UUID> findIdsByManager(@Param("tenantId") UUID tenantId, @Param("managerId") UUID managerId);
}
