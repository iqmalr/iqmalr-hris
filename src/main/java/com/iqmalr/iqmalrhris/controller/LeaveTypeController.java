package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.request.LeaveTypeRequest;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.LeaveTypeResponse;
import com.iqmalr.iqmalrhris.service.LeaveTypeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Leave Type")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.LEAVE_TYPES)
public class LeaveTypeController {
    private final LeaveTypeService leaveTypeService;

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @GetMapping
    public ResponseEntity<CommonResponse<List<LeaveTypeResponse>>> list() {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_GET, leaveTypeService.list());
    }

    @PreAuthorize(Roles.TENANT_ADMIN)
    @PostMapping
    public ResponseEntity<CommonResponse<LeaveTypeResponse>> create(@Valid @RequestBody LeaveTypeRequest request) {
        return CommonResponse.of(HttpStatus.CREATED, ApiBash.SUCCESS_CREATE, leaveTypeService.create(request));
    }

    @PreAuthorize(Roles.TENANT_ADMIN)
    @PutMapping(ApiBash.BY_ID)
    public ResponseEntity<CommonResponse<LeaveTypeResponse>> update(@PathVariable UUID id, @Valid @RequestBody LeaveTypeRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, leaveTypeService.update(id, request));
    }

    @PreAuthorize(Roles.TENANT_ADMIN)
    @DeleteMapping(ApiBash.BY_ID)
    public ResponseEntity<CommonResponse<Void>> delete(@PathVariable UUID id) {
        leaveTypeService.delete(id);
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_DELETE, null);
    }
}
