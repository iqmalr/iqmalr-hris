package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.request.TrackBatchRequest;
import com.iqmalr.iqmalrhris.model.response.TrackBatchResponse;
import com.iqmalr.iqmalrhris.model.response.TrackPointResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface TrackingService {
    TrackBatchResponse record(TrackBatchRequest request);

    List<TrackPointResponse> latest();

    Page<TrackPointResponse> route(UUID employeeId, LocalDate date, Pageable pageable);
}
