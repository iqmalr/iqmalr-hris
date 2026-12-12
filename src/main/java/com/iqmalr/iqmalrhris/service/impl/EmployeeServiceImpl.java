package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.constant.UserRole;
import com.iqmalr.iqmalrhris.entity.Employee;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.request.CreateEmployeeRequest;
import com.iqmalr.iqmalrhris.model.request.UpdateEmployeeRequest;
import com.iqmalr.iqmalrhris.model.response.EmployeeResponse;
import com.iqmalr.iqmalrhris.repository.EmployeeRepository;
import com.iqmalr.iqmalrhris.repository.TeamRepository;
import com.iqmalr.iqmalrhris.repository.UserAccountRepository;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final TeamRepository teamRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    @Override
    @Transactional
    public EmployeeResponse create(CreateEmployeeRequest request) {
        UserAccount actor = currentUser.get();
        UUID tenantId = actor.getTenant().getId();
        if (request.role() == UserRole.ROLE_SUPER_ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, Constant.ROLE_NOT_ALLOWED);
        }
        checkTeam(request.teamId(), request.role(), tenantId);
        try {
            UserAccount user = userAccountRepository.saveAndFlush(UserAccount.builder()
                    .tenant(actor.getTenant())
                    .username(request.username())
                    .password(passwordEncoder.encode(request.password()))
                    .role(request.role())
                    .build());
            Employee employee = employeeRepository.saveAndFlush(Employee.builder()
                    .tenantId(tenantId)
                    .userId(user.getId())
                    .teamId(request.teamId())
                    .code(request.code())
                    .fullName(request.fullName())
                    .phone(request.phone())
                    .joinDate(request.joinDate())
                    .build());
            return EmployeeResponse.from(employee);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.EMPLOYEE_DUPLICATE);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EmployeeResponse> list(Pageable pageable) {
        UserAccount actor = currentUser.get();
        UUID tenantId = actor.getTenant().getId();
        if (actor.getRole() == UserRole.ROLE_ADMIN) {
            return employeeRepository.findByTenantId(tenantId, pageable).map(EmployeeResponse::from);
        }
        List<UUID> teamIds = managedTeamIds(actor);
        if (teamIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return employeeRepository.findByTenantIdAndTeamIdIn(tenantId, teamIds, pageable).map(EmployeeResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse me() {
        return EmployeeResponse.from(employeeRepository.findByUserId(currentUser.get().getId())
                .orElseThrow(EmployeeServiceImpl::notFound));
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse get(UUID id) {
        UserAccount actor = currentUser.get();
        Employee target = findInTenant(id, actor);
        if (!canSee(actor, target)) {
            throw notFound();
        }
        return EmployeeResponse.from(target);
    }

    @Override
    @Transactional
    public EmployeeResponse update(UUID id, UpdateEmployeeRequest request) {
        UserAccount actor = currentUser.get();
        Employee target = findInTenant(id, actor);
        UserRole role = userAccountRepository.findById(target.getUserId()).orElseThrow(EmployeeServiceImpl::notFound).getRole();
        checkTeam(request.teamId(), role, actor.getTenant().getId());
        target.setFullName(request.fullName());
        target.setPhone(request.phone());
        target.setTeamId(request.teamId());
        return EmployeeResponse.from(target);
    }

    private void checkTeam(UUID teamId, UserRole role, UUID tenantId) {
        if (teamId == null) {
            return;
        }
        if (role != UserRole.ROLE_SALES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, Constant.TEAM_ONLY_FOR_SALES);
        }
        teamRepository.findByIdAndTenantId(teamId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.TEAM_NOT_FOUND));
    }

    private boolean canSee(UserAccount actor, Employee target) {
        if (actor.getRole() == UserRole.ROLE_ADMIN) {
            return true;
        }
        if (target.getUserId().equals(actor.getId())) {
            return true;
        }
        return actor.getRole() == UserRole.ROLE_MANAGER && target.getTeamId() != null && managedTeamIds(actor).contains(target.getTeamId());
    }

    private List<UUID> managedTeamIds(UserAccount actor) {
        Optional<Employee> self = employeeRepository.findByUserId(actor.getId());
        return self.map(e -> teamRepository.findIdsByManager(actor.getTenant().getId(), e.getId())).orElse(List.of());
    }

    private Employee findInTenant(UUID id, UserAccount actor) {
        return employeeRepository.findByIdAndTenantId(id, actor.getTenant().getId()).orElseThrow(EmployeeServiceImpl::notFound);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.EMPLOYEE_NOT_FOUND);
    }
}
