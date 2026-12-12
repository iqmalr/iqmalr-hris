package com.iqmalr.iqmalrhris.constant;

public final class Roles {
    public static final String SUPER_ADMIN_ONLY = "hasAuthority('ROLE_SUPER_ADMIN')";
    public static final String TENANT_ADMIN = "hasAuthority('ROLE_ADMIN')";
    public static final String ADMIN_OR_MANAGER = "hasAnyAuthority('ROLE_ADMIN','ROLE_MANAGER')";
    public static final String TENANT_MEMBERS = "hasAnyAuthority('ROLE_ADMIN','ROLE_MANAGER','ROLE_SALES')";

    private Roles() {
    }
}
