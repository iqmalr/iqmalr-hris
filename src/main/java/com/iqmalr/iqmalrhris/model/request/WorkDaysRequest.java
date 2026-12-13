package com.iqmalr.iqmalrhris.model.request;

import jakarta.validation.constraints.NotEmpty;

import java.time.DayOfWeek;
import java.util.Set;

public record WorkDaysRequest(@NotEmpty Set<DayOfWeek> workDays) {
}
