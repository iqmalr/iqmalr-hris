package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.request.AttendancePointRequest;
import com.iqmalr.iqmalrhris.model.request.CompleteVisitRequest;
import com.iqmalr.iqmalrhris.model.request.PlanVisitRequest;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.VisitResponse;
import com.iqmalr.iqmalrhris.service.VisitService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Tag(name = "Visits")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.VISITS)
@PreAuthorize(Roles.TENANT_MEMBERS)
public class VisitController {
    private final VisitService visitService;

    @PostMapping
    public ResponseEntity<CommonResponse<VisitResponse>> plan(@Valid @RequestBody PlanVisitRequest request) {
        return CommonResponse.of(HttpStatus.CREATED, ApiBash.SUCCESS_CREATE, visitService.plan(request));
    }

    @PostMapping(ApiBash.VISIT_CHECK_IN)
    public ResponseEntity<CommonResponse<VisitResponse>> checkIn(@PathVariable UUID id, @Valid @RequestBody AttendancePointRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, visitService.checkIn(id, request));
    }

    @PostMapping(ApiBash.VISIT_COMPLETE)
    public ResponseEntity<CommonResponse<VisitResponse>> complete(@PathVariable UUID id, @Valid @RequestBody(required = false) CompleteVisitRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, visitService.complete(id, request));
    }

    @PostMapping(ApiBash.VISIT_CANCEL)
    public ResponseEntity<CommonResponse<VisitResponse>> cancel(@PathVariable UUID id) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, visitService.cancel(id));
    }

    @GetMapping(ApiBash.BY_ID)
    public ResponseEntity<CommonResponse<VisitResponse>> get(@PathVariable UUID id) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_GET, visitService.get(id));
    }

    @GetMapping
    public ResponseEntity<CommonResponse<List<VisitResponse>>> list(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return CommonResponse.page(ApiBash.SUCCESS_GET, visitService.list(employeeId, from, to,
                Paging.of(page, size, Sort.by(Sort.Direction.DESC, "plannedDate").and(Sort.by(Sort.Direction.DESC, "createdAt")))));
    }
}
