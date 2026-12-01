package com.smartcampus.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcampus.dto.ApiError;
import com.smartcampus.repository.AuthRepository;
import com.smartcampus.util.AccessTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;

@Component
public class BearerTokenFilter extends OncePerRequestFilter {
    public static final String AUTHENTICATED_USER_ID = "authenticatedUserId";
    private final AuthRepository authRepository;
    private final AccessTokenService tokenService;
    private final ObjectMapper objectMapper;

    public BearerTokenFilter(AuthRepository authRepository, AccessTokenService tokenService,
                             ObjectMapper objectMapper) {
        this.authRepository = authRepository;
        this.tokenService = tokenService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith(request.getContextPath() + "/api/")
                || request.getMethod().equalsIgnoreCase("OPTIONS")
                || path.equals(request.getContextPath() + "/api/auth/login")
                || path.equals(request.getContextPath() + "/api/auth/register")
                || path.equals(request.getContextPath() + "/api/health")
                || path.equals(request.getContextPath() + "/api/db-test");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")
                || authorization.length() <= "Bearer ".length()) {
            writeUnauthorized(request, response);
            return;
        }
        String token = authorization.substring("Bearer ".length()).trim();
        String userId = authRepository.findActiveUserId(tokenService.hash(token)).orElse(null);
        if (userId == null) {
            writeUnauthorized(request, response);
            return;
        }
        request.setAttribute(AUTHENTICATED_USER_ID, userId);
        filterChain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ApiError(
                Instant.now(), HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized",
                "A valid bearer token is required", request.getRequestURI(), Map.of()));
    }
}
