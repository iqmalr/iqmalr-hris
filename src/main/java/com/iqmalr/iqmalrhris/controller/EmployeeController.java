package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.request.CreateEmployeeRequest;
import com.iqmalr.iqmalrhris.model.request.UpdateEmployeeRequest;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.EmployeeResponse;
import com.iqmalr.iqmalrhris.service.EmployeeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Employees")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.EMPLOYEES)
public class EmployeeController {
    private final EmployeeService employeeService;

    @PreAuthorize(Roles.TENANT_ADMIN)
    @PostMapping
    public ResponseEntity<CommonResponse<EmployeeResponse>> create(@Valid @RequestBody CreateEmployeeRequest request) {
        return CommonResponse.of(HttpStatus.CREATED, ApiBash.SUCCESS_CREATE, employeeService.create(request));
    }

    @PreAuthorize(Roles.ADMIN_OR_MANAGER)
    @GetMapping
    public ResponseEntity<CommonResponse<List<EmployeeResponse>>> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return CommonResponse.page(ApiBash.SUCCESS_GET, employeeService.list(Paging.of(page, size)));
    }

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @GetMapping(ApiBash.ME)
    public ResponseEntity<CommonResponse<EmployeeResponse>> me() {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_GET, employeeService.me());
    }

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @GetMapping(ApiBash.BY_ID)
    public ResponseEntity<CommonResponse<EmployeeResponse>> get(@PathVariable UUID id) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_GET, employeeService.get(id));
    }

    @PreAuthorize(Roles.TENANT_ADMIN)
    @PutMapping(ApiBash.BY_ID)
    public ResponseEntity<CommonResponse<EmployeeResponse>> update(@PathVariable UUID id, @Valid @RequestBody UpdateEmployeeRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, employeeService.update(id, request));
    }
}
