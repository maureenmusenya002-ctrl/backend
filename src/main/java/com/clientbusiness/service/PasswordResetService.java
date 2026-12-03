package com.clientbusiness.service;

import com.clientbusiness.exception.ApiException;
import com.clientbusiness.model.PasswordResetToken;
import com.clientbusiness.model.User;
import com.clientbusiness.repository.PasswordResetTokenRepository;
import com.clientbusiness.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class PasswordResetService {

    private final UserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder encoder;
    private final MailService mail;
    private final String frontendUrl;
    private final long validMinutes;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(UserRepository users, PasswordResetTokenRepository tokens,
                                PasswordEncoder encoder, MailService mail,
                                @Value("${app.frontend-url}") String frontendUrl,
                                @Value("${app.reset.token-minutes}") long validMinutes) {
        this.users = users;
        this.tokens = tokens;
        this.encoder = encoder;
        this.mail = mail;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
        this.validMinutes = validMinutes;
    }

    /** Always completes silently, so callers cannot tell whether an email is registered. */
    @Transactional
    public void requestReset(String emailInput) {
        tokens.deleteByExpiresAtBefore(Instant.now());
        users.findByEmailIgnoreCase(emailInput.trim()).ifPresent(user -> {
            tokens.deleteByUserId(user.getId());          // only the newest link works
            byte[] raw = new byte[32];
            random.nextBytes(raw);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
            tokens.save(new PasswordResetToken(user.getId(), hash(token),
                    Instant.now().plus(validMinutes, ChronoUnit.MINUTES)));
            mail.sendPasswordReset(user.getEmail(), user.getFullName(),
                    frontendUrl + "/reset-password.html?token=" + token);
        });
    }

    @Transactional
    public void reset(String token, String newPassword) {
        PasswordResetToken t = tokens.findByTokenHash(hash(token.trim()))
                .filter(x -> !x.isExpired())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST,
                        "This reset link is invalid or has expired. Please request a new one."));
        User u = users.findById(t.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "This reset link is invalid."));
        u.setPasswordHash(encoder.encode(newPassword));
        users.save(u);
        tokens.deleteByUserId(u.getId());                  // single use
    }

    private static String hash(String token) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
