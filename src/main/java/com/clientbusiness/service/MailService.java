package com.clientbusiness.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Sends the password-reset email. If no SMTP server is configured (MAIL_HOST empty),
 * the reset link is printed in the server console instead, which is handy for local development.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final String from;
    private final String host;
    private final long validMinutes;

    public MailService(ObjectProvider<JavaMailSender> sender,
                       @Value("${app.mail.from}") String from,
                       @Value("${spring.mail.host:}") String host,
                       @Value("${app.reset.token-minutes}") long validMinutes) {
        this.sender = sender;
        this.from = from;
        this.host = host == null ? "" : host.trim();
        this.validMinutes = validMinutes;
    }

    public void sendPasswordReset(String to, String name, String link) {
        JavaMailSender mailSender = sender.getIfAvailable();
        if (host.isEmpty() || mailSender == null) {
            log.warn("SMTP is not configured (set MAIL_HOST in .env). Password reset link for {}: {}", to, link);
            return;
        }
        try {
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(from);
            m.setTo(to);
            m.setSubject("Reset your Client Business password");
            m.setText("Hello " + name + ",\n\n"
                    + "We received a request to reset your password. Click the link below to choose a new one:\n\n"
                    + link + "\n\n"
                    + "This link is valid for " + validMinutes + " minutes and can be used once.\n"
                    + "If you did not ask for this, you can safely ignore this email.\n\n"
                    + "Client Business");
            mailSender.send(m);
        } catch (Exception e) {
            // Never reveal mail problems to the caller (that would leak which emails exist).
            log.error("Could not send password reset email to {}: {}", to, e.getMessage());
        }
    }
}
