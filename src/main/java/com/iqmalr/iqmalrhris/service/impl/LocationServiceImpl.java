package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.constant.LocationType;
import com.iqmalr.iqmalrhris.constant.UserRole;
import com.iqmalr.iqmalrhris.entity.Location;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.request.CreateLocationRequest;
import com.iqmalr.iqmalrhris.model.request.UpdateLocationRequest;
import com.iqmalr.iqmalrhris.model.response.LocationResponse;
import com.iqmalr.iqmalrhris.repository.LocationRepository;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.LocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LocationServiceImpl implements LocationService {
    private final LocationRepository locationRepository;
    private final CurrentUser currentUser;

    @Override
    @Transactional
    public LocationResponse create(CreateLocationRequest request) {
        UserAccount actor = currentUser.get();
        requireAdminForOffice(actor, request.type());
        return LocationResponse.from(locationRepository.save(Location.builder()
                .tenantId(actor.getTenant().getId())
                .type(request.type())
                .name(request.name())
                .address(request.address())
                .latitude(request.latitude())
                .longitude(request.longitude())
                .radiusMeters(request.radiusMeters() == null ? Constant.DEFAULT_RADIUS_METERS : request.radiusMeters())
                .createdBy(actor.getId())
                .build()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LocationResponse> list(LocationType type, Pageable pageable) {
        UUID tenantId = currentUser.get().getTenant().getId();
        Page<Location> page = type == null
                ? locationRepository.findByTenantId(tenantId, pageable)
                : locationRepository.findByTenantIdAndType(tenantId, type, pageable);
        return page.map(LocationResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public LocationResponse get(UUID id) {
        return LocationResponse.from(find(id, currentUser.get()));
    }

    @Override
    @Transactional
    public LocationResponse update(UUID id, UpdateLocationRequest request) {
        UserAccount actor = currentUser.get();
        Location location = find(id, actor);
        requireAdminForOffice(actor, location.getType());
        location.setName(request.name());
        location.setAddress(request.address());
        location.setLatitude(request.latitude());
        location.setLongitude(request.longitude());
        location.setRadiusMeters(request.radiusMeters());
        return LocationResponse.from(location);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        UserAccount actor = currentUser.get();
        Location location = find(id, actor);
        requireAdminForOffice(actor, location.getType());
        locationRepository.delete(location);
    }

    private Location find(UUID id, UserAccount actor) {
        return locationRepository.findByIdAndTenantId(id, actor.getTenant().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.LOCATION_NOT_FOUND));
    }

    private static void requireAdminForOffice(UserAccount actor, LocationType type) {
        if (type == LocationType.OFFICE && actor.getRole() != UserRole.ROLE_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, Constant.OFFICE_ADMIN_ONLY);
        }
    }
}
