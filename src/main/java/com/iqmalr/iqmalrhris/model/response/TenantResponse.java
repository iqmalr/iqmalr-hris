package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.entity.Tenant;

import java.util.UUID;

public record TenantResponse(UUID id, String code, String name) {
    public static TenantResponse from(Tenant t) {
        return new TenantResponse(t.getId(), t.getCode(), t.getName());
    }
}
