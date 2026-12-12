package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.constant.LocationType;
import com.iqmalr.iqmalrhris.entity.Location;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface LocationRepository extends JpaRepository<Location, UUID> {
    Optional<Location> findByIdAndTenantId(UUID id, UUID tenantId);

    Page<Location> findByTenantId(UUID tenantId, Pageable pageable);

    Page<Location> findByTenantIdAndType(UUID tenantId, LocationType type, Pageable pageable);
}
