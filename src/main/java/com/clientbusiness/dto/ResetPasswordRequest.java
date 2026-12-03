package com.clientbusiness.dto;

import jakarta.validation.constraints.*;

public record ResetPasswordRequest(
        @NotBlank(message = "Reset token is missing.") String token,
        @NotBlank(message = "Password is required.") @Size(min = 8, max = 100, message = "Password must be at least 8 characters.") String password
) {}
