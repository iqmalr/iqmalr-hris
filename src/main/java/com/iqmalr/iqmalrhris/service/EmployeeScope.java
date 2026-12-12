package com.iqmalr.iqmalrhris.service;

import com.iqmalr.iqmalrhris.constant.UserRole;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.repository.EmployeeRepository;
import com.iqmalr.iqmalrhris.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class EmployeeScope {
    private final EmployeeRepository employeeRepository;
    private final TeamRepository teamRepository;

    public List<UUID> visibleIds(UserAccount actor) {
        if (actor.getRole() == UserRole.ROLE_ADMIN) {
            return null;
        }
        List<UUID> ids = new ArrayList<>();
        UUID tenantId = actor.getTenant().getId();
        employeeRepository.findByUserId(actor.getId()).ifPresent(self -> {
            ids.add(self.getId());
            if (actor.getRole() == UserRole.ROLE_MANAGER) {
                List<UUID> teamIds = teamRepository.findIdsByManager(tenantId, self.getId());
                if (!teamIds.isEmpty()) {
                    ids.addAll(employeeRepository.findIdsByTeamIds(tenantId, teamIds));
                }
            }
        });
        return ids;
    }
}
