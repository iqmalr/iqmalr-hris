package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.request.AttendancePointRequest;
import com.iqmalr.iqmalrhris.model.request.CompleteVisitRequest;
import com.iqmalr.iqmalrhris.model.request.PlanVisitRequest;
import com.iqmalr.iqmalrhris.model.response.VisitResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.UUID;

public interface VisitService {
    VisitResponse plan(PlanVisitRequest request);

    VisitResponse checkIn(UUID id, AttendancePointRequest request);

    VisitResponse complete(UUID id, CompleteVisitRequest request);

    VisitResponse cancel(UUID id);

    VisitResponse get(UUID id);

    Page<VisitResponse> list(UUID employeeId, LocalDate from, LocalDate to, Pageable pageable);
}
