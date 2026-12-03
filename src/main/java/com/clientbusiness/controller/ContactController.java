package com.clientbusiness.controller;

import com.clientbusiness.dto.*;
import com.clientbusiness.model.ContactMessage;
import com.clientbusiness.repository.ContactMessageRepository;
import com.clientbusiness.service.AuthService;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contact")
public class ContactController {

    private final ContactMessageRepository repo;
    private final AuthService auth;

    public ContactController(ContactMessageRepository repo, AuthService auth) {
        this.repo = repo;
        this.auth = auth;
    }

    /** Admin: every message sent through the contact form, newest first. */
    @GetMapping
    public List<ContactMessage> all(@RequestHeader(value = "Authorization", required = false) String header) {
        auth.requireAdmin(header);
        return repo.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping
    public ResponseEntity<ApiMessage> submit(@Valid @RequestBody ContactRequest req) {
        ContactMessage m = new ContactMessage();
        m.setName(req.name().trim());
        m.setEmail(req.email().trim());
        m.setPhone(req.phone().trim());
        m.setMessage(req.message().trim());
        repo.save(m);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiMessage("Thank you! Your message has been received."));
    }
}
