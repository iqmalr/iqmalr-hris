package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.request.TenantRequest;
import com.iqmalr.iqmalrhris.model.response.TenantResponse;

public interface TenantService {
    TenantResponse create(TenantRequest request);
}
