package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.request.LeaveTypeRequest;
import com.iqmalr.iqmalrhris.model.response.LeaveTypeResponse;

import java.util.List;
import java.util.UUID;

public interface LeaveTypeService {
    List<LeaveTypeResponse> list();

    LeaveTypeResponse create(LeaveTypeRequest request);

    LeaveTypeResponse update(UUID id, LeaveTypeRequest request);

    void delete(UUID id);

    void seedDefaults(UUID tenantId);
}
