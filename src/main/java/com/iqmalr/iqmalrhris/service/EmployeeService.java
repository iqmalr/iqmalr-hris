package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.model.request.CreateEmployeeRequest;
import com.iqmalr.iqmalrhris.model.request.UpdateEmployeeRequest;
import com.iqmalr.iqmalrhris.model.response.EmployeeResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface EmployeeService {
    EmployeeResponse create(CreateEmployeeRequest request);

    Page<EmployeeResponse> list(Pageable pageable);

    EmployeeResponse me();

    EmployeeResponse get(UUID id);

    EmployeeResponse update(UUID id, UpdateEmployeeRequest request);
}
