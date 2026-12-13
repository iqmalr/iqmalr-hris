package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.response.AnomalyResponse;
import com.iqmalr.iqmalrhris.repository.AnomalyRepository;
import com.iqmalr.iqmalrhris.repository.EmployeeRepository;
import com.iqmalr.iqmalrhris.service.AnomalyService;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.EmployeeScope;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AnomalyServiceImpl implements AnomalyService {
    private final AnomalyRepository anomalyRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeScope employeeScope;
    private final CurrentUser currentUser;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Page<AnomalyResponse> list(UUID employeeId, LocalDate from, LocalDate to, Pageable pageable) {
        UserAccount actor = currentUser.get();
        UUID tenantId = actor.getTenant().getId();
        LocalDate today = LocalDate.now(clock);
        LocalDateTime start = (from == null ? today.minusDays(Constant.DEFAULT_LIST_DAYS) : from).atStartOfDay();
        LocalDateTime end = (to == null ? today : to).plusDays(1).atStartOfDay();

        List<UUID> visible = employeeScope.visibleIds(actor);
        if (employeeId != null) {
            boolean allowed = visible == null
                    ? employeeRepository.findByIdAndTenantId(employeeId, tenantId).isPresent()
                    : visible.contains(employeeId);
            if (!allowed) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.EMPLOYEE_NOT_FOUND);
            }
            visible = List.of(employeeId);
        }
        if (visible == null) {
            return anomalyRepository.search(tenantId, start, end, pageable).map(AnomalyResponse::from);
        }
        if (visible.isEmpty()) {
            return Page.empty(pageable);
        }
        return anomalyRepository.searchByEmployees(tenantId, visible, start, end, pageable).map(AnomalyResponse::from);
    }
}
