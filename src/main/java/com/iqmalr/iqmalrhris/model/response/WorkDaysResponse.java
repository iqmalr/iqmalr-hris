package com.iqmalr.iqmalrhris.model.response;

import java.time.DayOfWeek;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public record WorkDaysResponse(List<DayOfWeek> workDays) {
    public static WorkDaysResponse from(String encoded) {
        return new WorkDaysResponse(encoded.chars().mapToObj(c -> DayOfWeek.of(c - '0')).toList());
    }

    public static String encode(Collection<DayOfWeek> days) {
        return days.stream().sorted().map(d -> String.valueOf(d.getValue())).collect(Collectors.joining());
    }
}
