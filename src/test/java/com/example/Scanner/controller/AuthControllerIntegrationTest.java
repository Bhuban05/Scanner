package com.example.Scanner.controller;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.example.Scanner.entity.enums.AuditAction;
import com.example.Scanner.repository.AuditLogRepository;
import com.example.Scanner.repository.RefreshTokenRepository;
import com.example.Scanner.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerIntegrationTest {

    @Autowired com.example.Scanner.repository.SimilarityReviewRepository reviews;
    @Autowired com.example.Scanner.repository.AssetLinkRepository links;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired RefreshTokenRepository tokens;
    @Autowired AuditLogRepository audit;

    @BeforeEach
    void clean() {
        reviews.deleteAll();
        links.deleteAll();
        audit.deleteAll();
        tokens.deleteAll();
        users.deleteAll();
    }

    private MvcResult register(String username, String password) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "email", username + "@example.test",
                                "password", password))))
                .andReturn();
    }

    private JsonNode body(MvcResult r) throws Exception {
        return mapper.readTree(r.getResponse().getContentAsString());
    }

    private String json(Object o) throws Exception {
        return mapper.writeValueAsString(o);
    }

    @Test
    void firstUserIsAdminLaterUsersAreAnalysts() throws Exception {
        MvcResult first = register("admin1", "Passw0rdA");
        assertThat(first.getResponse().getStatus()).isEqualTo(201);
        assertThat(body(first).at("/user/role").asText()).isEqualTo("ADMIN");

        MvcResult second = register("analyst1", "Passw0rdA");
        assertThat(body(second).at("/user/role").asText()).isEqualTo("ANALYST");
        // Password is stored as a BCrypt hash, never as plain text.
        assertThat(users.findByUsernameIgnoreCase("analyst1").orElseThrow().getPasswordHash())
                .startsWith("$2").doesNotContain("Passw0rdA");
    }

    @Test
    void duplicateAndWeakRegistrationsAreRejected() throws Exception {
        register("bob", "Passw0rdA");
        assertThat(register("BOB", "Passw0rdA").getResponse().getStatus()).isEqualTo(409);

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "carol", "email", "carol@example.test",
                                "password", "alllowercase"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void loginAccessProtectedEndpointAndBadPassword() throws Exception {
        register("dave", "Passw0rdA");

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "dave", "password", "WrongPass1"))))
                .andExpect(status().isUnauthorized());

        MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "dave", "password", "Passw0rdA"))))
                .andExpect(status().isOk()).andReturn();
        String access = body(login).get("accessToken").asText();

        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("dave"));
        mvc.perform(get("/api/dashboard/overview").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalScans").value(0));

        assertThat(audit.findAll()).extracting("action").contains(AuditAction.LOGIN_FAILED, AuditAction.LOGIN_SUCCESS);
    }

    @Test
    void refreshRotatesTokenAndReuseRevokesAllSessions() throws Exception {
        String refresh1 = body(register("erin", "Passw0rdA")).get("refreshToken").asText();

        MvcResult r = mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("refreshToken", refresh1))))
                .andExpect(status().isOk()).andReturn();
        String refresh2 = body(r).get("refreshToken").asText();
        assertThat(refresh2).isNotEqualTo(refresh1);

        // Reusing the rotated token is treated as theft: rejected, and the new token is revoked too.
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("refreshToken", refresh1))))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("refreshToken", refresh2))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesRefreshToken() throws Exception {
        String refresh = body(register("frank", "Passw0rdA")).get("refreshToken").asText();
        mvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("refreshToken", refresh))))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("refreshToken", refresh))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changePasswordRequiresCurrentPassword() throws Exception {
        String access = body(register("gina", "Passw0rdA")).get("accessToken").asText();
        mvc.perform(post("/api/users/me/password").header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("currentPassword", "nope", "newPassword", "NewPassw0rd"))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/users/me/password").header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("currentPassword", "Passw0rdA", "newPassword", "NewPassw0rd"))))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "gina", "password", "NewPassw0rd"))))
                .andExpect(status().isOk());
    }

    @Test
    void analystCannotUseAdminEndpoints() throws Exception {
        String adminToken = body(register("root", "Passw0rdA")).get("accessToken").asText();
        String analystToken = body(register("helen", "Passw0rdA")).get("accessToken").asText();

        mvc.perform(get("/api/users").header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));

        Long helenId = users.findByUsernameIgnoreCase("helen").orElseThrow().getId();
        mvc.perform(patch("/api/users/" + helenId).header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("enabled", false))))
                .andExpect(status().isOk());
        // A disabled account's existing access token stops working immediately.
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isUnauthorized());
    }
}
