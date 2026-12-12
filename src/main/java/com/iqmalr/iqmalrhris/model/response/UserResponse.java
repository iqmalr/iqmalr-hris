package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.entity.UserAccount;

import java.util.UUID;

public record UserResponse(UUID id, UUID tenantId, String username, String role, String roleName) {
    public static UserResponse from(UserAccount u) {
        return new UserResponse(u.getId(), u.getTenant() == null ? null : u.getTenant().getId(),
                u.getUsername(), u.getRole().name(), u.getRole().getDescription());
    }
}
