package com.clientbusiness;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1",
        "app.admin.email=admin@clientbusiness.com",
        "app.admin.password=Admin@12345",
        "app.auth.secret=test-secret-test-secret-test-secret-1234"
})
@AutoConfigureMockMvc
class ApiTest {

    @Autowired MockMvc mvc;
    @Autowired com.clientbusiness.repository.PasswordResetTokenRepository resetTokens;
    @Autowired com.clientbusiness.repository.UserRepository userRepo;

    @Test
    void passwordRecovery() throws Exception {
        String reg = "{\"fullName\":\"Rita\",\"email\":\"rita@x.com\",\"phone\":\"0700\",\"password\":\"oldpassword1\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(reg)).andExpect(status().isCreated());

        // Same answer for known and unknown emails
        mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"nobody@x.com\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"rita@x.com\"}"))
                .andExpect(status().isOk());
        org.junit.jupiter.api.Assertions.assertEquals(1, resetTokens.count());

        // A made-up token is rejected
        mvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"bogus\",\"password\":\"newpassword1\"}")).andExpect(status().isBadRequest());

        // Plant a token we know (the real one only exists in the email) and use it
        String raw = "known-test-token";
        String hash = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        Long uid = userRepo.findByEmailIgnoreCase("rita@x.com").orElseThrow().getId();
        resetTokens.save(new com.clientbusiness.model.PasswordResetToken(uid, hash, java.time.Instant.now().plusSeconds(600)));
        mvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + raw + "\",\"password\":\"newpassword1\"}")).andExpect(status().isOk());
        // single use
        mvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + raw + "\",\"password\":\"another12345\"}")).andExpect(status().isBadRequest());
        // old password dead, new one works
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"rita@x.com\",\"password\":\"oldpassword1\"}")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"rita@x.com\",\"password\":\"newpassword1\"}")).andExpect(status().isOk());
    }

    @Test
    void fullFlow() throws Exception {
        String reg = "{\"fullName\":\"Jane\",\"email\":\"jane@x.com\",\"phone\":\"0700\",\"password\":\"password1\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(reg)).andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(reg)).andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"jane@x.com\",\"password\":\"nope\"}")).andExpect(status().isUnauthorized());
        MvcResult r = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"jane@x.com\",\"password\":\"password1\"}")).andExpect(status().isOk()).andReturn();
        String body = r.getResponse().getContentAsString();
        String token = body.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
        assertTrue(token.contains("."));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/contact").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"A\",\"email\":\"a@b.com\",\"phone\":\"1\",\"message\":\"hi\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/contact").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"A\",\"email\":\"bad\",\"phone\":\"1\",\"message\":\"hi\"}")).andExpect(status().isBadRequest());
        // Services now require login
        mvc.perform(get("/api/services")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/services/binding")).andExpect(status().isUnauthorized());
        String auth = "Bearer " + token;
        mvc.perform(get("/api/services").header("Authorization", auth)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(5));
        mvc.perform(get("/api/services/binding").header("Authorization", auth)).andExpect(status().isOk()).andExpect(jsonPath("$.offerings.length()").value(4));
        mvc.perform(get("/api/services/nope").header("Authorization", auth)).andExpect(status().isNotFound());

        // A normal customer cannot use the admin portal or manage services
        mvc.perform(post("/api/auth/admin-login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"jane@x.com\",\"password\":\"password1\"}")).andExpect(status().isForbidden());
        String svc = "{\"name\":\"Typing\",\"summary\":\"Typing services\",\"offerings\":[{\"title\":\"CV Typing\",\"description\":\"d\"}]}";
        mvc.perform(post("/api/services").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON).content(svc))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/orders").header("Authorization", auth)).andExpect(status().isForbidden());

        // Customer orders
        mvc.perform(post("/api/orders").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"serviceSlug\":\"binding\",\"itemTitle\":\"Spiral Binding\",\"quantity\":3,\"notes\":\"urgent\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"serviceSlug\":\"binding\",\"itemTitle\":\"x\",\"quantity\":1}")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/orders/mine").header("Authorization", auth)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));

        // Admin login + manage services / orders
        MvcResult ar = mvc.perform(post("/api/auth/admin-login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@clientbusiness.com\",\"password\":\"Admin@12345\"}")).andExpect(status().isOk()).andReturn();
        String adminAuth = "Bearer " + ar.getResponse().getContentAsString().replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
        MvcResult created = mvc.perform(post("/api/services").header("Authorization", adminAuth).contentType(MediaType.APPLICATION_JSON).content(svc))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.slug").value("typing")).andReturn();
        mvc.perform(post("/api/services").header("Authorization", adminAuth).contentType(MediaType.APPLICATION_JSON).content(svc))
                .andExpect(status().isConflict());
        String id = created.getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1");
        mvc.perform(get("/api/services").header("Authorization", auth)).andExpect(jsonPath("$.length()").value(6));
        mvc.perform(delete("/api/services/" + id).header("Authorization", auth)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/services/" + id).header("Authorization", adminAuth)).andExpect(status().isOk());
        mvc.perform(get("/api/services").header("Authorization", auth)).andExpect(jsonPath("$.length()").value(5));
        mvc.perform(get("/api/orders").header("Authorization", adminAuth)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(put("/api/orders/1/status").header("Authorization", adminAuth).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"COMPLETED\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
    }
}
