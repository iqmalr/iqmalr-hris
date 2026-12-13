package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.request.TenantRequest;
import com.iqmalr.iqmalrhris.model.request.WorkDaysRequest;
import com.iqmalr.iqmalrhris.model.response.TenantResponse;
import com.iqmalr.iqmalrhris.model.response.WorkDaysResponse;

public interface TenantService {
    TenantResponse create(TenantRequest request);

    WorkDaysResponse workDays();

    WorkDaysResponse updateWorkDays(WorkDaysRequest request);
}
