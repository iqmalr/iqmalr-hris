package com.iqmalr.iqmalrhris.model.request;

import jakarta.validation.constraints.Size;

public record LeaveDecisionRequest(@Size(max = 500) String note) {
}
