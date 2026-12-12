package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.constant.UserRole;
import com.iqmalr.iqmalrhris.entity.Employee;
import com.iqmalr.iqmalrhris.entity.Team;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.request.TeamRequest;
import com.iqmalr.iqmalrhris.model.response.TeamResponse;
import com.iqmalr.iqmalrhris.repository.EmployeeRepository;
import com.iqmalr.iqmalrhris.repository.TeamRepository;
import com.iqmalr.iqmalrhris.repository.UserAccountRepository;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.TeamService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TeamServiceImpl implements TeamService {
    private final TeamRepository teamRepository;
    private final EmployeeRepository employeeRepository;
    private final UserAccountRepository userAccountRepository;
    private final CurrentUser currentUser;

    @Override
    @Transactional
    public TeamResponse create(TeamRequest request) {
        UUID tenantId = currentUser.get().getTenant().getId();
        requireManager(request.managerId(), tenantId);
        return save(Team.builder().tenantId(tenantId).name(request.name()).managerId(request.managerId()).build());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TeamResponse> list(Pageable pageable) {
        UserAccount actor = currentUser.get();
        UUID tenantId = actor.getTenant().getId();
        if (actor.getRole() == UserRole.ROLE_ADMIN) {
            return teamRepository.findByTenantId(tenantId, pageable).map(TeamResponse::from);
        }
        return employeeRepository.findByUserId(actor.getId())
                .map(self -> teamRepository.findByTenantIdAndManagerId(tenantId, self.getId(), pageable).map(TeamResponse::from))
                .orElse(Page.empty(pageable));
    }

    @Override
    @Transactional
    public TeamResponse update(UUID id, TeamRequest request) {
        UUID tenantId = currentUser.get().getTenant().getId();
        Team team = teamRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.TEAM_NOT_FOUND));
        requireManager(request.managerId(), tenantId);
        team.setName(request.name());
        team.setManagerId(request.managerId());
        return save(team);
    }

    private TeamResponse save(Team team) {
        try {
            return TeamResponse.from(teamRepository.saveAndFlush(team));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.TEAM_DUPLICATE);
        }
    }

    private void requireManager(UUID managerId, UUID tenantId) {
        Employee manager = employeeRepository.findByIdAndTenantId(managerId, tenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.EMPLOYEE_NOT_FOUND));
        UserAccount user = userAccountRepository.findById(manager.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.EMPLOYEE_NOT_FOUND));
        if (user.getRole() != UserRole.ROLE_MANAGER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, Constant.NOT_A_MANAGER);
        }
    }
}
