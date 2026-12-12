package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.request.TenantRequest;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.TenantResponse;
import com.iqmalr.iqmalrhris.service.TenantService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Tenants")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.TENANTS)
public class TenantController {
    private final TenantService tenantService;

    @PreAuthorize(Roles.SUPER_ADMIN_ONLY)
    @PostMapping
    public ResponseEntity<CommonResponse<TenantResponse>> create(@Valid @RequestBody TenantRequest request) {
        return CommonResponse.of(HttpStatus.CREATED, ApiBash.SUCCESS_CREATE, tenantService.create(request));
    }
}
