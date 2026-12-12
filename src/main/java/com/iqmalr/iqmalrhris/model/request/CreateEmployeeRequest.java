package com.iqmalr.iqmalrhris.model.request;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.constant.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record CreateEmployeeRequest(
        @NotBlank @Size(min = 3, max = 50) String username,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotNull UserRole role,
        @NotBlank @Size(max = 30) @Pattern(regexp = Constant.CODE_REGEX) String code,
        @NotBlank @Size(max = 100) String fullName,
        @Size(max = 30) String phone,
        @NotNull LocalDate joinDate,
        UUID teamId) {
}
