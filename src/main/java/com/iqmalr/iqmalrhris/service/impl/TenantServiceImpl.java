package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.constant.UserRole;
import com.iqmalr.iqmalrhris.entity.Tenant;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.request.TenantRequest;
import com.iqmalr.iqmalrhris.model.response.TenantResponse;
import com.iqmalr.iqmalrhris.repository.TenantRepository;
import com.iqmalr.iqmalrhris.repository.UserAccountRepository;
import com.iqmalr.iqmalrhris.service.TenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements TenantService {
    private final TenantRepository tenantRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public TenantResponse create(TenantRequest request) {
        try {
            Tenant tenant = tenantRepository.saveAndFlush(Tenant.builder()
                    .code(request.code())
                    .name(request.name())
                    .build());
            userAccountRepository.saveAndFlush(UserAccount.builder()
                    .tenant(tenant)
                    .username(request.adminUsername())
                    .password(passwordEncoder.encode(request.adminPassword()))
                    .role(UserRole.ROLE_ADMIN)
                    .build());
            return TenantResponse.from(tenant);
        } catch (DataIntegrityViolationException e) {

            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.TENANT_DUPLICATE);
        }
    }
}
