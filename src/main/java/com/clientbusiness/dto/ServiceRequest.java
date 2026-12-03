package com.clientbusiness.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

/** Body an admin sends to create a service. */
public record ServiceRequest(
        @NotBlank(message = "Service name is required.") @Size(max = 100) String name,
        @Size(max = 150) String heading,
        @NotBlank(message = "A short summary is required.") @Size(max = 1000) String summary,
        @Size(max = 2000) String intro,
        @Valid List<OfferingRequest> offerings
) {
    public record OfferingRequest(
            @NotBlank(message = "Every offering needs a title.") @Size(max = 255) String title,
            @Size(max = 1000) String description,
            @Min(value=0, message="Price cannot be negative.") double price) {}
}
