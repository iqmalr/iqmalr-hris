package com.iqmalr.iqmalrhris.model.request;

import com.iqmalr.iqmalrhris.constant.Constant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TenantRequest(
        @NotBlank @Size(max = 30) @Pattern(regexp = Constant.TENANT_CODE_REGEX) String code,
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(min = 3, max = 50) String adminUsername,
        @NotBlank @Size(min = 8, max = 100) String adminPassword) {
}
