package com.iqmalr.iqmalrhris.model.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record TrackBatchRequest(@NotEmpty @Size(max = 100) List<@Valid TrackPointRequest> points) {
}
