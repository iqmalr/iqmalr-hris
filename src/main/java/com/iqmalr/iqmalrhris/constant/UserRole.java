package com.iqmalr.iqmalrhris.constant;

import lombok.Getter;

@Getter
public enum UserRole {

    ROLE_SUPER_ADMIN("Super Admin"),
    ROLE_ADMIN("Admin"),
    ROLE_MANAGER("Manajer"),
    ROLE_SALES("Sales");
    private final String description;

    UserRole(String description) {
        this.description = description;
    }
}
