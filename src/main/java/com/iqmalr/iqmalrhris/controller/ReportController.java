package com.iqmalr.iqmalrhris.controller;

import com.iqmalr.iqmalrhris.constant.ApiBash;
import com.iqmalr.iqmalrhris.constant.Roles;
import com.iqmalr.iqmalrhris.model.response.CommonResponse;
import com.iqmalr.iqmalrhris.model.response.ReportRowResponse;
import com.iqmalr.iqmalrhris.service.ReportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Reports")
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiBash.REPORTS)
@PreAuthorize(Roles.TENANT_MEMBERS)
public class ReportController {
    private final ReportService reportService;

    @GetMapping(ApiBash.REPORT_SUMMARY)
    public ResponseEntity<CommonResponse<List<ReportRowResponse>>> summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return CommonResponse.of(HttpStatus.OK, ApiBash.SUCCESS_GET, reportService.summary(from, to));
    }
}
