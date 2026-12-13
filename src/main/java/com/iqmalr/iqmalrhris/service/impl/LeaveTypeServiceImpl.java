package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.entity.LeaveType;
import com.iqmalr.iqmalrhris.model.request.LeaveTypeRequest;
import com.iqmalr.iqmalrhris.model.response.LeaveTypeResponse;
import com.iqmalr.iqmalrhris.repository.LeaveTypeRepository;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.LeaveTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LeaveTypeServiceImpl implements LeaveTypeService {
    private final LeaveTypeRepository leaveTypeRepository;
    private final CurrentUser currentUser;

    @Override
    @Transactional(readOnly = true)
    public List<LeaveTypeResponse> list() {
        return leaveTypeRepository.findByTenantIdOrderByName(tenantId()).stream().map(LeaveTypeResponse::from).toList();
    }

    @Override
    @Transactional
    public LeaveTypeResponse create(LeaveTypeRequest request) {
        return LeaveTypeResponse.from(leaveTypeRepository.saveAndFlush(apply(LeaveType.builder().tenantId(tenantId()).build(), request)));
    }

    @Override
    @Transactional
    public LeaveTypeResponse update(UUID id, LeaveTypeRequest request) {
        return LeaveTypeResponse.from(leaveTypeRepository.saveAndFlush(apply(find(id), request)));
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        leaveTypeRepository.delete(find(id));
    }

    @Override
    @Transactional
    public void seedDefaults(UUID tenantId) {
        leaveTypeRepository.saveAll(List.of(
                LeaveType.builder().tenantId(tenantId).name(Constant.LEAVE_TYPE_ANNUAL).annualQuotaDays(Constant.DEFAULT_ANNUAL_LEAVE_DAYS).build(),
                LeaveType.builder().tenantId(tenantId).name(Constant.LEAVE_TYPE_SICK).requiresDocument(true).build(),
                LeaveType.builder().tenantId(tenantId).name(Constant.LEAVE_TYPE_BEREAVEMENT).maxDaysPerRequest(Constant.DEFAULT_BEREAVEMENT_DAYS).build()));
    }

    private LeaveType find(UUID id) {
        return leaveTypeRepository.findByIdAndTenantId(id, tenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.LEAVE_TYPE_NOT_FOUND));
    }

    private UUID tenantId() {
        return currentUser.get().getTenant().getId();
    }

    private static LeaveType apply(LeaveType type, LeaveTypeRequest request) {
        type.setName(request.name().trim());
        type.setAnnualQuotaDays(request.annualQuotaDays());
        type.setMaxDaysPerRequest(request.maxDaysPerRequest());
        type.setRequiresDocument(request.requiresDocument());
        return type;
    }
}
