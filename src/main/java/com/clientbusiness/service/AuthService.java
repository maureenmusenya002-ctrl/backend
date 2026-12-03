package com.clientbusiness.service;

import com.clientbusiness.dto.*;
import com.clientbusiness.exception.ApiException;
import com.clientbusiness.model.User;
import com.clientbusiness.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public AuthService(UserRepository users, PasswordEncoder encoder, TokenService tokens) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    public void register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        User u = new User();
        u.setFullName(req.fullName().trim());
        u.setEmail(email);
        u.setPhone(req.phone().trim());
        u.setPasswordHash(encoder.encode(req.password()));
        users.save(u);
    }

    public AuthResponse login(LoginRequest req) {
        User u = users.findByEmailIgnoreCase(req.email().trim())
                .filter(x -> encoder.matches(req.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
        return new AuthResponse("Login successful!", tokens.create(u.getId()), UserDto.from(u));
    }

    /** Admin portal login: valid credentials AND the ADMIN role are both required. */
    public AuthResponse adminLogin(LoginRequest req) {
        User u = users.findByEmailIgnoreCase(req.email().trim())
                .filter(x -> encoder.matches(req.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
        if (!u.isAdmin()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account is not an administrator.");
        }
        return new AuthResponse("Admin login successful!", tokens.create(u.getId()), UserDto.from(u));
    }

    /** Throws 401 unless the request carries a valid token. */
    public User requireUser(String authorizationHeader) {
        return currentUser(authorizationHeader);
    }

    /** Throws 401 if not logged in, 403 if logged in but not an admin. */
    public User requireAdmin(String authorizationHeader) {
        User u = currentUser(authorizationHeader);
        if (!u.isAdmin()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Administrator access required.");
        }
        return u;
    }

    public User currentUser(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Please log in.");
        }
        Long id = tokens.verify(authorizationHeader.substring(7))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Session expired. Please log in again."));
        return users.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account no longer exists."));
    }
}
