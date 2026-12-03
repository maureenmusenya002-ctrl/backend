package com.clientbusiness.controller;

import com.clientbusiness.dto.*;
import com.clientbusiness.service.AuthService;
import com.clientbusiness.service.PasswordResetService;
import com.clientbusiness.repository.UserRepository;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;
    private final PasswordResetService reset;
    private final UserRepository userRepo;

    public AuthController(AuthService auth, PasswordResetService reset, UserRepository userRepo) {
        this.auth = auth;
        this.reset = reset;
        this.userRepo = userRepo;
    }

    /** Admin: all registered accounts (no password data), newest first. */
    @GetMapping("/users")
    public List<java.util.Map<String, Object>> users(
            @RequestHeader(value = "Authorization", required = false) String header) {
        auth.requireAdmin(header);
        return userRepo.findAll().stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .map(u -> java.util.Map.<String, Object>of(
                        "id", u.getId(), "fullName", u.getFullName(), "email", u.getEmail(),
                        "phone", u.getPhone() == null ? "" : u.getPhone(),
                        "role", u.getRole(), "createdAt", u.getCreatedAt()))
                .toList();
    }

    @PostMapping("/register")
    public ResponseEntity<ApiMessage> register(@Valid @RequestBody RegisterRequest req) {
        auth.register(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiMessage("Registration successful! You can now log in."));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req);
    }

    @PostMapping("/admin-login")
    public AuthResponse adminLogin(@Valid @RequestBody LoginRequest req) {
        return auth.adminLogin(req);
    }

    /** Same answer whether or not the email exists, so accounts cannot be probed. */
    @PostMapping("/forgot-password")
    public ApiMessage forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        reset.requestReset(req.email());
        return new ApiMessage("If an account with that email exists, a password reset link has been sent.");
    }

    @PostMapping("/reset-password")
    public ApiMessage resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        reset.reset(req.token(), req.password());
        return new ApiMessage("Your password has been reset. You can now log in.");
    }

    @GetMapping("/me")
    public UserDto me(@RequestHeader(value = "Authorization", required = false) String header) {
        return UserDto.from(auth.currentUser(header));
    }
}
