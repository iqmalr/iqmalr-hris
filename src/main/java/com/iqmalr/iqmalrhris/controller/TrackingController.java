package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.request.TrackBatchRequest;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.TrackBatchResponse;
import com.iqmalr.iqmalrhris.model.response.TrackPointResponse;
import com.iqmalr.iqmalrhris.service.TrackingService;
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

@Tag(name = "Tracking")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.TRACKING)
public class TrackingController {
    private final TrackingService trackingService;

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @PostMapping(ApiBash.TRACK_POINTS)
    public ResponseEntity<CommonResponse<TrackBatchResponse>> record(@Valid @RequestBody TrackBatchRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_CREATE, trackingService.record(request));
    }

    @PreAuthorize(Roles.ADMIN_OR_MANAGER)
    @GetMapping(ApiBash.TRACK_LATEST)
    public ResponseEntity<CommonResponse<List<TrackPointResponse>>> latest() {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_GET, trackingService.latest());
    }

    @PreAuthorize(Roles.TENANT_MEMBERS)
    @GetMapping(ApiBash.TRACK_ROUTE)
    public ResponseEntity<CommonResponse<List<TrackPointResponse>>> route(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "100") int size) {
        return CommonResponse.page(ApiBash.SUCCESS_GET, trackingService.route(employeeId, date, Paging.of(page, size, Sort.by(Sort.Direction.ASC, "recordedAt"))));
    }
}
