package com.clientbusiness.dto;

import jakarta.validation.constraints.*;

public record ForgotPasswordRequest(
        @NotBlank(message = "Email is required.") @Email(message = "Enter a valid email address.") String email
) {}
