package com.clientbusiness.dto;

import jakarta.validation.constraints.*;

public record OrderRequest(
        @NotBlank(message = "Please choose a service.") String serviceSlug,
        @NotBlank(message = "Please choose what you want to order.") @Size(max = 255) String itemTitle,
        @Min(value = 1, message = "Quantity must be at least 1.") @Max(value = 100000, message = "Quantity is too large.") int quantity,
        @Size(max = 1000, message = "Notes are too long (max 1000 characters).") String notes,
        @NotBlank String bookingDate, @NotBlank String bookingTime, @NotBlank String paymentMethod
) {}
