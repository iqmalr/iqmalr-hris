package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.LocationType;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.request.CreateLocationRequest;
import com.iqmalr.iqmalrhris.model.request.UpdateLocationRequest;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.LocationResponse;
import com.iqmalr.iqmalrhris.service.LocationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Locations")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.LOCATIONS)
public class LocationController {
    private final LocationService locationService;

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @PostMapping
    public ResponseEntity<CommonResponse<LocationResponse>> create(@Valid @RequestBody CreateLocationRequest request) {
        return CommonResponse.of(HttpStatus.CREATED, ApiBash.SUCCESS_CREATE, locationService.create(request));
    }

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @GetMapping
    public ResponseEntity<CommonResponse<List<LocationResponse>>> list(
            @RequestParam(required = false) LocationType type,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return CommonResponse.page(ApiBash.SUCCESS_GET, locationService.list(type, Paging.of(page, size)));
    }

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @GetMapping(ApiBash.BY_ID)
    public ResponseEntity<CommonResponse<LocationResponse>> get(@PathVariable UUID id) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_GET, locationService.get(id));
    }

    @PreAuthorize(Roles.ADMIN_OR_MANAGER)
    @PutMapping(ApiBash.BY_ID)
    public ResponseEntity<CommonResponse<LocationResponse>> update(@PathVariable UUID id, @Valid @RequestBody UpdateLocationRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, locationService.update(id, request));
    }

    @PreAuthorize(Roles.ADMIN_OR_MANAGER)
    @DeleteMapping(ApiBash.BY_ID)
    public ResponseEntity<CommonResponse<Void>> delete(@PathVariable UUID id) {
        locationService.delete(id);
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_DELETE, null);
    }
}
