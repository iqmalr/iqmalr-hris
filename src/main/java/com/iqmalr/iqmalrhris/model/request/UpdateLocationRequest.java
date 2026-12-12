package com.iqmalr.iqmalrhris.model.request;

import jakarta.validation.constraints.*;

public record UpdateLocationRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 255) String address,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude,
        @NotNull @Min(10) @Max(1000) Integer radiusMeters) {
}
