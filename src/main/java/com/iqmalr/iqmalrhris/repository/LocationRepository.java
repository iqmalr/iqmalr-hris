package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.constant.LocationType;
import com.iqmalr.iqmalrhris.entity.Location;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface LocationRepository extends JpaRepository<Location, UUID> {
    Optional<Location> findByIdAndTenantId(UUID id, UUID tenantId);

    Page<Location> findByTenantId(UUID tenantId, Pageable pageable);

    Page<Location> findByTenantIdAndType(UUID tenantId, LocationType type, Pageable pageable);

    @Query(value = "SELECT ST_DWithin(l.geog, CAST(ST_SetSRID(ST_MakePoint(:lng, :lat), 4326) AS geography), l.radius_meters) "
            + "FROM m_location l WHERE l.id = :id AND l.tenant_id = :tenantId AND l.deleted_at IS NULL", nativeQuery = true)
    Optional<Boolean> isWithinRadius(@Param("tenantId") UUID tenantId, @Param("id") UUID id, @Param("lat") double lat, @Param("lng") double lng);

    @Query(value = "SELECT l.id FROM m_location l WHERE l.tenant_id = :tenantId AND l.type = 'OFFICE' AND l.deleted_at IS NULL "
            + "AND ST_DWithin(l.geog, CAST(ST_SetSRID(ST_MakePoint(:lng, :lat), 4326) AS geography), l.radius_meters) "
            + "ORDER BY ST_Distance(l.geog, CAST(ST_SetSRID(ST_MakePoint(:lng, :lat), 4326) AS geography)) LIMIT 1", nativeQuery = true)
    Optional<UUID> findOfficeWithin(@Param("tenantId") UUID tenantId, @Param("lat") double lat, @Param("lng") double lng);
}
