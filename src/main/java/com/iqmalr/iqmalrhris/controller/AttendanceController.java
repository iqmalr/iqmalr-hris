package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.request.AttendancePointRequest;
import com.iqmalr.iqmalrhris.model.response.AttendanceResponse;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.service.AttendanceService;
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

@Tag(name = "Attendance")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.ATTENDANCES)
@PreAuthorize(Roles.TENANT_MEMBERS)
public class AttendanceController {
    private final AttendanceService attendanceService;

    @PostMapping(ApiBash.CHECK_IN)
    public ResponseEntity<CommonResponse<AttendanceResponse>> checkIn(@Valid @RequestBody AttendancePointRequest request) {
        return CommonResponse.of(HttpStatus.CREATED, ApiBash.SUCCESS_CREATE, attendanceService.checkIn(request));
    }

    @PostMapping(ApiBash.CHECK_OUT)
    public ResponseEntity<CommonResponse<AttendanceResponse>> checkOut(@Valid @RequestBody AttendancePointRequest request) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_UPDATE, attendanceService.checkOut(request));
    }

    @GetMapping
    public ResponseEntity<CommonResponse<List<AttendanceResponse>>> list(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return CommonResponse.page(ApiBash.SUCCESS_GET,
                attendanceService.list(employeeId, from, to, Paging.of(page, size, Sort.by(Sort.Direction.DESC, "checkInAt"))));
    }
}
