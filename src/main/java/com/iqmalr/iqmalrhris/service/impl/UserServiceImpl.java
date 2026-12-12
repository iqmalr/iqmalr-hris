package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.constant.UserRole;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.request.ChangePasswordRequest;
import com.iqmalr.iqmalrhris.model.request.CreateUserRequest;
import com.iqmalr.iqmalrhris.model.response.UserResponse;
import com.iqmalr.iqmalrhris.repository.UserAccountRepository;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.TokenBlacklistService;
import com.iqmalr.iqmalrhris.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;
    private final TokenBlacklistService tokenBlacklistService;

    @Override
    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (request.role() == UserRole.ROLE_SUPER_ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, Constant.ROLE_NOT_ALLOWED);
        }
        UserAccount user = UserAccount.builder()
                .tenant(currentUser.get().getTenant())
                .username(request.username())
                .password(passwordEncoder.encode(request.password()))
                .role(request.role())
                .build();
        try {
            userAccountRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {

            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.USERNAME_DUPLICATE);
        }
        return UserResponse.from(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> list(Pageable pageable) {
        return userAccountRepository.findByTenantId(currentUser.get().getTenant().getId(), pageable).map(UserResponse::from);
    }

    @Override
    @Transactional
    public void deactivate(UUID id) {
        UserAccount actor = currentUser.get();
        UserAccount target = findInTenant(id, actor);
        if (target.getId().equals(actor.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.CANNOT_DEACTIVATE_SELF);
        }
        if (target.getRole() == UserRole.ROLE_ADMIN
                && userAccountRepository.countByTenantIdAndRole(actor.getTenant().getId(), UserRole.ROLE_ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, Constant.CANNOT_DEACTIVATE_LAST_ADMIN);
        }
        userAccountRepository.delete(target);
        tokenBlacklistService.revokeUser(target.getUsername());
    }

    @Override
    @Transactional
    public void changePassword(UUID id, ChangePasswordRequest request) {
        UserAccount actor = currentUser.get();
        boolean owner = actor.getId().equals(id);
        UserAccount target = owner ? actor : findAsTenantAdmin(id, actor);
        if (owner && (request.oldPassword() == null
                || !passwordEncoder.matches(request.oldPassword(), target.getPassword()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, Constant.OLD_PASSWORD_WRONG);
        }
        target.setPassword(passwordEncoder.encode(request.newPassword()));
    }

    private UserAccount findAsTenantAdmin(UUID id, UserAccount actor) {
        if (actor.getRole() != UserRole.ROLE_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, Constant.ACCESS_DENIED);
        }
        return findInTenant(id, actor);
    }

    private UserAccount findInTenant(UUID id, UserAccount actor) {
        return userAccountRepository.findByIdAndTenantId(id, actor.getTenant().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.USER_NOT_FOUND));
    }
}
