package com.iqmalr.iqmalrhris.model.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.YearMonth;
import java.util.UUID;

public record SetTargetRequest(
        @NotNull UUID employeeId,
        @NotNull YearMonth month,
        @NotNull @Min(1) @Max(1000) Integer visits) {
}
