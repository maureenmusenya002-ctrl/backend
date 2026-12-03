package com.clientbusiness.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank(message = "Full name is required.") @Size(max = 100) String fullName,
        @NotBlank(message = "Email is required.") @Email(message = "Enter a valid email address.") @Size(max = 150) String email,
        @NotBlank(message = "Phone number is required.") @Size(max = 30) String phone,
        @NotBlank(message = "Password is required.") @Size(min = 8, max = 100, message = "Password must be at least 8 characters.") String password
) {}
