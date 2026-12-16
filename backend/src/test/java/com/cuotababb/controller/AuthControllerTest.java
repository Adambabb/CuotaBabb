package com.cuotababb.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.greaterThan;

import com.cuotababb.dto.auth.AuthResult;
import com.cuotababb.dto.auth.RegisterRequest;
import com.cuotababb.entity.RefreshToken;
import com.cuotababb.entity.User;
import com.cuotababb.entity.UserRole;
import com.cuotababb.repository.UserRepository;
import com.cuotababb.service.AuthService;
import com.cuotababb.service.RefreshTokenService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository users;
    
    @Autowired
    private RefreshTokenService refreshtokens;
    
    @Autowired
    AuthService services;

    @Test
    public void registerCreatesTenantOwnerAndRefreshCookie() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Adam",
                                  "email": "adam@example.com",
                                  "password": "helloAdam",
                                  "tenantName": "Acme"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresInSeconds").value(900))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        containsString("refresh_token=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        containsString("Path=/api/v1/auth")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE,
                        containsString("Max-Age=2592000")));

        User user = users.findByEmail("adam@example.com").orElseThrow();
        assertEquals(UserRole.OWNER, user.getRole());
        assertEquals("Acme", user.getTenant().getName());
    }
    
    @Test
    public void logoutClearsToken() throws Exception {
        
        RegisterRequest registerRequest=new RegisterRequest("Adam","adam@gmail.com" ,"helloAdam", "acme");
        
        AuthResult result= services.register(registerRequest);
        
        Cookie refreshCookie = new Cookie("refresh_token", result.refreshToken());
        
        mockMvc.perform(post("/api/v1/auth/logout")
                .cookie(refreshCookie))
        .andExpect(status().isNoContent())
        .andExpect(header().string(HttpHeaders.SET_COOKIE,
                containsString("Path=/api/v1/auth")))
        .andExpect(header().string(HttpHeaders.SET_COOKIE,
                containsString("Max-Age=0")));
        
        Optional<RefreshToken> raw=refreshtokens.validate(result.refreshToken());
        
        assertTrue(raw.isEmpty());
        
    }
    
    @Test
    public void loginReturnsOk() throws Exception {
        
        RegisterRequest registerRequest=new RegisterRequest("Login","login@gmail.com" ,"helloLogin", "login");
        
        AuthResult result= services.register(registerRequest);
                
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "login@gmail.com",
                          "password": "helloLogin"
                        }
                        """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.accessToken").isNotEmpty())
        .andExpect(jsonPath("$.expiresInSeconds").value(greaterThan(0)))
        .andExpect(header().string(HttpHeaders.SET_COOKIE,
                containsString("refresh_token=")))
        .andExpect(header().string(HttpHeaders.SET_COOKIE,
                containsString("HttpOnly")))
        .andExpect(header().string(HttpHeaders.SET_COOKIE,
                containsString("Path=/api/v1/auth")))
        .andExpect(header().string(HttpHeaders.SET_COOKIE,
                containsString("Max-Age=2592000")));

	User user = users.findByEmail("login@gmail.com").orElseThrow();
	assertTrue(user.getLastLoginAt()!=null);
    }
    
    @Test
    public void refreshCorrect() throws Exception {
        AuthResult initial = services.register(new RegisterRequest(
                "Refresh", "refresh@example.com", "helloRefresh", "RefreshCo"));

        String oldRaw = initial.refreshToken();
        assertTrue(refreshtokens.validate(oldRaw).isPresent());

        MvcResult result = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", oldRaw)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresInSeconds").value(900))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/api/v1/auth")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=2592000")))
                .andReturn();

        String setCookie = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        String newRaw = setCookie.split(";", 2)[0].substring("refresh_token=".length());

        assertTrue(refreshtokens.validate(oldRaw).isEmpty());
        assertTrue(refreshtokens.validate(newRaw).isPresent());
    }
    
    @Test
    public void refreshIncorrect() throws Exception {

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", "no-token")))
                .andExpect(status().isUnauthorized());
        
    }
    
    @Test
    public void loginIncorrect() throws Exception {

    	RegisterRequest registerRequest=new RegisterRequest("Login","login@gmail.com" ,"helloLogin", "login");
        
        services.register(registerRequest);
                
       mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "login@gmail.com",
                          "password": "PassIncorrect"
                        }
                        """))
        .andExpect(status().isUnauthorized())
        .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));        
       
       assertTrue(users.findByEmail("login@gmail.com").orElseThrow().getLastLoginAt() == null);
    }
    
    @Test
    public void registerDuplicated() throws Exception {
    	
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Register",
                          "email": "register@example.com",
                          "password": "helloRegister",
                          "tenantName": "register"
                        }
                        """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.accessToken").isNotEmpty())
        .andExpect(jsonPath("$.expiresInSeconds").value(900))
        .andExpect(header().string(HttpHeaders.SET_COOKIE,
                containsString("refresh_token=")))
        .andExpect(header().string(HttpHeaders.SET_COOKIE,
                containsString("HttpOnly")))
        .andExpect(header().string(HttpHeaders.SET_COOKIE,
                containsString("Path=/api/v1/auth")))
        .andExpect(header().string(HttpHeaders.SET_COOKIE,
                containsString("Max-Age=2592000")));
        
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                        "name": "Register2",
                        "email": "register@example.com",
                        "password": "helloRegister2",
                        "tenantName": "register2"
                      }
                      """))
        .andExpect(status().isConflict());
    }
    
    @Test
    public void registerMalformedJsonReturnsBadRequest() throws Exception {
    	
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Adam",
                                  "email": "adam@example.com",
                                  "password": "helloAdam",
                                  "tenantName": "Acme"
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request"))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    @Test
    public void registerInvalidBodyReturnsBadRequest() throws Exception {
    	
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "email": "validation@example.com",
                                  "password": "helloValidation",
                                  "tenantName": "ValidationCo"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    @Test
    public void registerEmptySlugReturnsBadRequest() throws Exception {
    	
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Slug Empty",
                                  "email": "slug-empty@example.com",
                                  "password": "helloSlugEmpty",
                                  "tenantName": "!!!"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("slug")));
    }

    @Test
    public void registerDuplicatedSlugReturnsConflict() throws Exception {
    	
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Slug One",
                                  "email": "slug-one@example.com",
                                  "password": "helloSlugOne",
                                  "tenantName": "Acme"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Slug Two",
                                  "email": "slug-two@example.com",
                                  "password": "helloSlugTwo",
                                  "tenantName": "Acme!"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("slug")))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }
}