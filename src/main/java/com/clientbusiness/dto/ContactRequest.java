package com.clientbusiness.dto;

import jakarta.validation.constraints.*;

public record ContactRequest(
        @NotBlank(message = "Name is required.") @Size(max = 100) String name,
        @NotBlank(message = "Email is required.") @Email(message = "Enter a valid email address.") @Size(max = 150) String email,
        @NotBlank(message = "Phone number is required.") @Size(max = 30) String phone,
        @NotBlank(message = "Message is required.") @Size(max = 4000, message = "Message is too long (max 4000 characters).") String message
) {}
