package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.constant.LeaveStatus;
import com.iqmalr.iqmalrhris.model.request.LeaveDecisionRequest;
import com.iqmalr.iqmalrhris.model.request.SubmitLeaveRequest;
import com.iqmalr.iqmalrhris.model.response.LeaveBalanceResponse;
import com.iqmalr.iqmalrhris.model.response.LeaveResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface LeaveService {
    LeaveResponse submit(SubmitLeaveRequest request);

    Page<LeaveResponse> list(UUID employeeId, LeaveStatus status, Pageable pageable);

    LeaveResponse decide(UUID id, LeaveStatus decision, LeaveDecisionRequest request);

    LeaveResponse cancel(UUID id);

    List<LeaveBalanceResponse> balance(UUID employeeId);
}
