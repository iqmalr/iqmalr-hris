package com.iqmalr.iqmalrhris.model.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record PlanVisitRequest(@NotNull UUID locationId, @NotNull LocalDate plannedDate) {
}
