package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.response.AnomalyResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.UUID;

public interface AnomalyService {
    Page<AnomalyResponse> list(UUID employeeId, LocalDate from, LocalDate to, Pageable pageable);
}
