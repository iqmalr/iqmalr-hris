package com.iqmalr.iqmalrhris.model.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdateEmployeeRequest(
        @NotBlank @Size(max = 100) String fullName,
        @Size(max = 30) String phone,
        UUID teamId) {
}
