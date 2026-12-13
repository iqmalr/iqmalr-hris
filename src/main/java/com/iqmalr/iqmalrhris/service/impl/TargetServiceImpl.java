package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.entity.Employee;
import com.iqmalr.iqmalrhris.entity.Target;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.request.SetTargetRequest;
import com.iqmalr.iqmalrhris.model.response.TargetResponse;
import com.iqmalr.iqmalrhris.repository.EmployeeRepository;
import com.iqmalr.iqmalrhris.repository.TargetRepository;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.EmployeeScope;
import com.iqmalr.iqmalrhris.service.TargetService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TargetServiceImpl implements TargetService {
    private final TargetRepository targetRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeScope employeeScope;
    private final CurrentUser currentUser;

    @Override
    @Transactional
    public TargetResponse set(SetTargetRequest request) {
        UserAccount actor = currentUser.get();
        UUID tenantId = actor.getTenant().getId();
        UUID employeeId = request.employeeId();
        List<UUID> visible = employeeScope.visibleIds(actor);
        boolean allowed = visible == null
                ? employeeRepository.findByIdAndTenantId(employeeId, tenantId).isPresent()
                : visible.contains(employeeId) && !isSelf(actor, employeeId);
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.EMPLOYEE_NOT_FOUND);
        }
        LocalDate month = request.month().atDay(1);
        Target target = targetRepository.findByTenantIdAndEmployeeIdAndMonth(tenantId, employeeId, month)
                .orElseGet(() -> Target.builder().tenantId(tenantId).employeeId(employeeId).month(month).build());
        target.setVisitsTarget(request.visits());
        return TargetResponse.from(targetRepository.save(target));
    }

    private boolean isSelf(UserAccount actor, UUID employeeId) {
        return employeeRepository.findByUserId(actor.getId()).map(Employee::getId).filter(employeeId::equals).isPresent();
    }
}
