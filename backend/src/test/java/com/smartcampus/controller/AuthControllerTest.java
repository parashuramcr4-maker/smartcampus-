package com.smartcampus.controller;

import com.smartcampus.config.BearerTokenFilter;
import com.smartcampus.dto.AuthResponse;
import com.smartcampus.repository.AuthRepository;
import com.smartcampus.service.AuthenticationService;
import com.smartcampus.util.AccessTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {
    private static final String USER_ID = "00000000-0000-4000-8000-000000000001";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationService authenticationService;

    @MockitoBean
    private AuthRepository authRepository;

    @MockitoBean
    private AccessTokenService accessTokenService;

    @Test
    void registersAnAccount() throws Exception {
        when(authenticationService.register(any())).thenReturn(authResponse());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Jamie Rivera","email":"jamie@example.edu",
                                 "password":"CampusPass#2026"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("test-token"))
                .andExpect(jsonPath("$.user.fullName").value("Jamie Rivera"));
    }

    @Test
    void validatesRegistrationAndLoginInputs() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"","email":"invalid","password":"short"}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"invalid","password":""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logsInAnAccount() throws Exception {
        when(authenticationService.login(any())).thenReturn(authResponse());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"jamie@example.edu","password":"CampusPass#2026"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.id").value(USER_ID));
    }

    @Test
    void returnsTheCurrentUser() throws Exception {
        when(authenticationService.currentUser(USER_ID)).thenReturn(authResponse().user());

        mockMvc.perform(get("/api/auth/me").requestAttr(
                        BearerTokenFilter.AUTHENTICATED_USER_ID, USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("jamie@example.edu"));
    }

    @Test
    void revokesTheCurrentTokenOnLogout() throws Exception {
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Signed out successfully"));

        verify(authenticationService).logout("test-token");
    }

    private AuthResponse authResponse() {
        return new AuthResponse("test-token", "Bearer", Instant.parse("2030-01-01T00:00:00Z"),
                new AuthResponse.UserResponse(USER_ID, "jamie@example.edu", "Jamie Rivera"));
    }
}
