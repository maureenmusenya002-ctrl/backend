package com.clientbusiness.config;

import com.clientbusiness.model.User;
import com.clientbusiness.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Makes sure one administrator account exists. Credentials come from application.properties
 * (or the APP_ADMIN_EMAIL / APP_ADMIN_PASSWORD environment variables). CHANGE THE DEFAULT PASSWORD.
 */
@Component
@Order(1)
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final boolean syncPassword;
    private final String email;
    private final String password;
    private final String name;

    public AdminSeeder(UserRepository users, PasswordEncoder encoder,
                       @Value("${app.admin.email}") String email,
                       @Value("${app.admin.password}") String password,
                       @Value("${app.admin.name}") String name,
                       @Value("${app.admin.sync-password:true}") boolean syncPassword) {
        this.syncPassword = syncPassword;
        this.users = users;
        this.encoder = encoder;
        this.email = email.trim().toLowerCase();
        this.password = password;
        this.name = name;
    }

    @Override
    public void run(String... args) {
        User admin = users.findByEmailIgnoreCase(email).orElse(null);
        if (admin == null) {
            admin = new User();
            admin.setFullName(name);
            admin.setEmail(email);
            admin.setPhone("-");
            admin.setPasswordHash(encoder.encode(password));
            admin.setRole("ADMIN");
            users.save(admin);
            log.info("Admin account created for {}", email);
            return;
        }
        boolean changed = false;
        if (!admin.isAdmin()) {
            admin.setRole("ADMIN");   // promote an existing account that uses the admin email
            changed = true;
        }
        // Keep the stored password in step with APP_ADMIN_PASSWORD, otherwise editing .env after the
        // first start has no effect and the admin gets "Invalid email or password".
        if (syncPassword && !encoder.matches(password, admin.getPasswordHash())) {
            admin.setPasswordHash(encoder.encode(password));
            changed = true;
            log.warn("Admin password for {} was reset to the value of APP_ADMIN_PASSWORD.", email);
        }
        if (changed) users.save(admin);
        log.info("Admin account ready: {}", email);
    }
}
