package com.iqmalr.iqmalrhris.model.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LeaveTypeRequest(
        @NotBlank @Size(max = 60) String name,
        @Min(1) @Max(365) Integer annualQuotaDays,
        @Min(1) @Max(365) Integer maxDaysPerRequest,
        boolean requiresDocument) {
}
