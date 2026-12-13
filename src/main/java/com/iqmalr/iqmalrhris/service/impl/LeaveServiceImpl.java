package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.constant.LeaveStatus;
import com.iqmalr.iqmalrhris.entity.Employee;
import com.iqmalr.iqmalrhris.entity.LeaveRequest;
import com.iqmalr.iqmalrhris.entity.LeaveType;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.request.LeaveDecisionRequest;
import com.iqmalr.iqmalrhris.model.request.SubmitLeaveRequest;
import com.iqmalr.iqmalrhris.model.response.LeaveBalanceResponse;
import com.iqmalr.iqmalrhris.model.response.LeaveResponse;
import com.iqmalr.iqmalrhris.repository.EmployeeRepository;
import com.iqmalr.iqmalrhris.repository.LeaveRequestRepository;
import com.iqmalr.iqmalrhris.repository.LeaveTypeRepository;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.EmployeeScope;
import com.iqmalr.iqmalrhris.service.LeaveService;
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
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LeaveServiceImpl implements LeaveService {
    private static final List<LeaveStatus> HOLDING = List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED);

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeScope employeeScope;
    private final CurrentUser currentUser;
    private final Clock clock;

    @Override
    @Transactional
    public LeaveResponse submit(SubmitLeaveRequest request) {
        UserAccount actor = currentUser.get();
        Employee employee = profileOf(actor);
        LeaveType type = leaveTypeRepository.findByIdAndTenantId(request.leaveTypeId(), employee.getTenantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.LEAVE_TYPE_NOT_FOUND));
        LocalDate start = request.startDate();
        LocalDate end = request.endDate();
        if (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) >= Constant.MAX_REPORT_DAYS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, Constant.LEAVE_RANGE_INVALID);
        }
        int days = workingDays(start, end, actor.getTenant().getWorkDays());
        if (days == 0) {
            throw unprocessable(Constant.LEAVE_NO_WORKING_DAYS);
        }
        if (type.getMaxDaysPerRequest() != null && days > type.getMaxDaysPerRequest()) {
            throw unprocessable(Constant.LEAVE_TOO_LONG);
        }
        if (type.isRequiresDocument() && (request.documentNote() == null || request.documentNote().isBlank())) {
            throw unprocessable(Constant.LEAVE_DOCUMENT_REQUIRED);
        }
        if (leaveRequestRepository.existsOverlap(employee.getId(), HOLDING, start, end)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.LEAVE_OVERLAP);
        }
        if (type.getAnnualQuotaDays() != null) {
            LocalDate periodStart = periodStart(employee.getJoinDate(), start);
            if (periodStart == null) {
                throw unprocessable(Constant.LEAVE_NOT_ELIGIBLE);
            }
            long used = leaveRequestRepository.usedDays(employee.getId(), type.getId(), HOLDING, periodStart, periodStart.plusYears(1));
            if (used + days > type.getAnnualQuotaDays()) {
                throw unprocessable(Constant.LEAVE_BALANCE_INSUFFICIENT);
            }
        }
        return LeaveResponse.from(leaveRequestRepository.save(LeaveRequest.builder()
                .tenantId(employee.getTenantId())
                .employeeId(employee.getId())
                .leaveTypeId(type.getId())
                .startDate(start)
                .endDate(end)
                .days(days)
                .reason(request.reason())
                .documentNote(request.documentNote())
                .status(LeaveStatus.PENDING)
                .build()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeaveResponse> list(UUID employeeId, LeaveStatus status, Pageable pageable) {
        UserAccount actor = currentUser.get();
        UUID tenantId = actor.getTenant().getId();
        List<UUID> visible = employeeScope.visibleIds(actor);
        if (employeeId != null) {
            requireVisible(visible, employeeId, tenantId);
            visible = List.of(employeeId);
        }
        if (visible == null) {
            return leaveRequestRepository.search(tenantId, status, pageable).map(LeaveResponse::from);
        }
        if (visible.isEmpty()) {
            return Page.empty(pageable);
        }
        return leaveRequestRepository.searchByEmployees(tenantId, visible, status, pageable).map(LeaveResponse::from);
    }

    @Override
    @Transactional
    public LeaveResponse decide(UUID id, LeaveStatus decision, LeaveDecisionRequest request) {
        UserAccount actor = currentUser.get();
        LeaveRequest leave = find(id, actor);
        List<UUID> visible = employeeScope.visibleIds(actor);
        if (visible != null && (!visible.contains(leave.getEmployeeId()) || isSelf(actor, leave.getEmployeeId()))) {
            throw notFound();
        }
        requirePending(leave);
        leave.setStatus(decision);
        leave.setDecidedBy(actor.getId());
        leave.setDecidedAt(LocalDateTime.now(clock));
        leave.setDecisionNote(request == null ? null : request.note());
        return LeaveResponse.from(leave);
    }

    @Override
    @Transactional
    public LeaveResponse cancel(UUID id) {
        UserAccount actor = currentUser.get();
        LeaveRequest leave = find(id, actor);
        if (!isSelf(actor, leave.getEmployeeId())) {
            throw notFound();
        }
        requirePending(leave);
        leave.setStatus(LeaveStatus.CANCELLED);
        return LeaveResponse.from(leave);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaveBalanceResponse> balance(UUID employeeId) {
        UserAccount actor = currentUser.get();
        UUID tenantId = actor.getTenant().getId();
        Employee employee;
        if (employeeId == null) {
            employee = profileOf(actor);
        } else {
            requireVisible(employeeScope.visibleIds(actor), employeeId, tenantId);
            employee = employeeRepository.findByIdAndTenantId(employeeId, tenantId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.EMPLOYEE_NOT_FOUND));
        }
        LocalDate periodStart = periodStart(employee.getJoinDate(), LocalDate.now(clock));
        return leaveTypeRepository.findByTenantIdOrderByName(tenantId).stream()
                .filter(type -> type.getAnnualQuotaDays() != null)
                .map(type -> {
                    if (periodStart == null) {
                        LocalDate eligibleFrom = employee.getJoinDate().plusYears(1);
                        return new LeaveBalanceResponse(type.getId(), type.getName(), false, eligibleFrom, eligibleFrom.plusYears(1), type.getAnnualQuotaDays(), 0, 0);
                    }
                    long used = leaveRequestRepository.usedDays(employee.getId(), type.getId(), HOLDING, periodStart, periodStart.plusYears(1));
                    return new LeaveBalanceResponse(type.getId(), type.getName(), true, periodStart, periodStart.plusYears(1),
                            type.getAnnualQuotaDays(), used, Math.max(0, type.getAnnualQuotaDays() - used));
                })
                .toList();
    }

    static int workingDays(LocalDate start, LocalDate end, String workDays) {
        int days = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (workDays.indexOf('0' + d.getDayOfWeek().getValue()) >= 0) {
                days++;
            }
        }
        return days;
    }

    static LocalDate periodStart(LocalDate joinDate, LocalDate on) {
        long years = ChronoUnit.YEARS.between(joinDate, on);
        return years < 1 ? null : joinDate.plusYears(years);
    }

    private LeaveRequest find(UUID id, UserAccount actor) {
        return leaveRequestRepository.findByIdAndTenantId(id, actor.getTenant().getId()).orElseThrow(LeaveServiceImpl::notFound);
    }

    private void requireVisible(List<UUID> visible, UUID employeeId, UUID tenantId) {
        boolean allowed = visible == null
                ? employeeRepository.findByIdAndTenantId(employeeId, tenantId).isPresent()
                : visible.contains(employeeId);
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.EMPLOYEE_NOT_FOUND);
        }
    }

    private boolean isSelf(UserAccount actor, UUID employeeId) {
        return employeeRepository.findByUserId(actor.getId()).map(Employee::getId).filter(employeeId::equals).isPresent();
    }

    private Employee profileOf(UserAccount actor) {
        return employeeRepository.findByUserId(actor.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, Constant.NO_PROFILE));
    }

    private static void requirePending(LeaveRequest leave) {
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.LEAVE_BAD_STATE);
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.LEAVE_NOT_FOUND);
    }

    private static ResponseStatusException unprocessable(String message) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, message);
    }
}
