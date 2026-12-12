package com.iqmalr.iqmalrhris.model.response;

import com.iqmalr.iqmalrhris.entity.Employee;

import java.time.LocalDate;
import java.util.UUID;

public record EmployeeResponse(UUID id, UUID userId, String code, String fullName, String phone, LocalDate joinDate, UUID teamId) {
    public static EmployeeResponse from(Employee e) {
        return new EmployeeResponse(e.getId(), e.getUserId(), e.getCode(), e.getFullName(), e.getPhone(), e.getJoinDate(), e.getTeamId());
    }
}
