package com.iqmalr.iqmalrhris.model.request;

import jakarta.validation.constraints.Size;

public record CompleteVisitRequest(@Size(max = 2000) String notes) {
}
