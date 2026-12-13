package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.LeaveStatus;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.request.LeaveDecisionRequest;
import com.iqmalr.iqmalrhris.model.request.SubmitLeaveRequest;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.LeaveBalanceResponse;
import com.iqmalr.iqmalrhris.model.response.LeaveResponse;
import com.iqmalr.iqmalrhris.service.LeaveService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Leave")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.LEAVES)
public class LeaveController {
    private final LeaveService leaveService;

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @PostMapping
    public ResponseEntity<CommonResponse<LeaveResponse>> submit(@Valid @RequestBody SubmitLeaveRequest request) {
        return CommonResponse.of(HttpStatus.CREATED, ApiBash.SUCCESS_CREATE, leaveService.submit(request));
    }

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @GetMapping
    public ResponseEntity<CommonResponse<List<LeaveResponse>>> list(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) LeaveStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return CommonResponse.page(ApiBash.SUCCESS_GET,
                leaveService.list(employeeId, status, Paging.of(page, size, Sort.by(Sort.Direction.DESC, "startDate"))));
    }

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @GetMapping(ApiBash.LEAVE_BALANCE)
    public ResponseEntity<CommonResponse<List<LeaveBalanceResponse>>> balance(@RequestParam(required = false) UUID employeeId) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_GET, leaveService.balance(employeeId));
    }

    @PreAuthorize(Roles.ADMIN_OR_MANAGER)
    @PostMapping(ApiBash.LEAVE_APPROVE)
    public ResponseEntity<CommonResponse<LeaveResponse>> approve(@PathVariable UUID id, @Valid @RequestBody(required = false) LeaveDecisionRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, leaveService.decide(id, LeaveStatus.APPROVED, request));
    }

    @PreAuthorize(Roles.ADMIN_OR_MANAGER)
    @PostMapping(ApiBash.LEAVE_REJECT)
    public ResponseEntity<CommonResponse<LeaveResponse>> reject(@PathVariable UUID id, @Valid @RequestBody(required = false) LeaveDecisionRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, leaveService.decide(id, LeaveStatus.REJECTED, request));
    }

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @PostMapping(ApiBash.LEAVE_CANCEL)
    public ResponseEntity<CommonResponse<LeaveResponse>> cancel(@PathVariable UUID id) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, leaveService.cancel(id));
    }
}
