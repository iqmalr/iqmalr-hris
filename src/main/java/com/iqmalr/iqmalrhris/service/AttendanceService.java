package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.request.AttendancePointRequest;
import com.iqmalr.iqmalrhris.model.response.AttendanceResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.UUID;

public interface AttendanceService {
    AttendanceResponse checkIn(AttendancePointRequest request);

    AttendanceResponse checkOut(AttendancePointRequest request);

    Page<AttendanceResponse> list(UUID employeeId, LocalDate from, LocalDate to, Pageable pageable);
}
