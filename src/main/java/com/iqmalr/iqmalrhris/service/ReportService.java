package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.response.ReportRowResponse;

import java.time.LocalDate;
import java.util.List;

public interface ReportService {
    List<ReportRowResponse> summary(LocalDate from, LocalDate to);
}
