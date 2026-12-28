package com.cuotababb.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.cuotababb.dto.auth.AuthResult;
import com.cuotababb.dto.auth.RegisterRequest;
import com.cuotababb.entity.User;
import com.cuotababb.repository.UserRepository;
import com.cuotababb.service.AuthService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest {

    private static final String PASSWORD = "helloPassword";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository users;

    @Test
    void meWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meWithInvalidTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer no-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meWithValidTokenReturnsCurrentUser() throws Exception {
        AuthResult auth = register("Adam", "adam.me@example.com", "Acme Security");
        User user = users.findByEmail("adam.me@example.com").orElseThrow();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.response().accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.name").value("Adam"))
                .andExpect(jsonPath("$.email").value("adam.me@example.com"))
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andExpect(jsonPath("$.tenant.name").value("Acme Security"))
                .andExpect(jsonPath("$.tenant.slug").value("acme-security"))
                .andExpect(jsonPath("$.tenant.isDemo").value(false));
    }

    @Test
    void meReturnsEachTenantsOwnProfile() throws Exception {
        AuthResult firstAuth = register("Alice", "alice@alpha.com", "Alpha Studio");
        AuthResult secondAuth = register("Bob", "bob@beta.com", "Beta Studio");

        User firstUser = users.findByEmail("alice@alpha.com").orElseThrow();
        User secondUser = users.findByEmail("bob@beta.com").orElseThrow();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + firstAuth.response().accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(firstUser.getId().toString()))
                .andExpect(jsonPath("$.email").value("alice@alpha.com"))
                .andExpect(jsonPath("$.tenant.name").value("Alpha Studio"));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secondAuth.response().accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(secondUser.getId().toString()))
                .andExpect(jsonPath("$.email").value("bob@beta.com"))
                .andExpect(jsonPath("$.tenant.name").value("Beta Studio"));
    }

    private AuthResult register(String name, String email, String tenantName) {
        return authService.register(new RegisterRequest(name, email, PASSWORD, tenantName));
    }
}
