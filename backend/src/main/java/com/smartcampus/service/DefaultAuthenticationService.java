package com.smartcampus.service;

import com.smartcampus.dto.AuthResponse;
import com.smartcampus.dto.LoginRequest;
import com.smartcampus.dto.RegisterRequest;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.exception.UnauthorizedException;
import com.smartcampus.model.CampusUser;
import com.smartcampus.repository.AuthRepository;
import com.smartcampus.util.AccessTokenService;
import com.smartcampus.util.PasswordHasher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class DefaultAuthenticationService implements AuthenticationService {
    private final AuthRepository authRepository;
    private final PasswordHasher passwordHasher;
    private final AccessTokenService tokenService;
    private final long tokenTtlHours;

    public DefaultAuthenticationService(
            AuthRepository authRepository,
            PasswordHasher passwordHasher,
            AccessTokenService tokenService,
            @Value("${app.auth.token-ttl-hours:12}") long tokenTtlHours) {
        this.authRepository = authRepository;
        this.passwordHasher = passwordHasher;
        this.tokenService = tokenService;
        this.tokenTtlHours = tokenTtlHours;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        CampusUser user = new CampusUser(UUID.randomUUID().toString(), email,
                request.fullName().trim(), passwordHasher.hash(request.password()), "ACTIVE");
        try {
            authRepository.insertUser(user);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("An account with this email already exists");
        }
        return issueToken(user);
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        CampusUser user = authRepository.findByEmail(email)
                .filter(candidate -> "ACTIVE".equalsIgnoreCase(candidate.getStatus())
                        && passwordHasher.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Email or password is incorrect"));
        return issueToken(user);
    }

    @Override
    public AuthResponse.UserResponse currentUser(String id) {
        CampusUser user = authRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account was not found"));
        return new AuthResponse.UserResponse(user.getId(), user.getEmail(), user.getFullName());
    }

    @Override
    public void logout(String accessToken) {
        authRepository.revokeSession(tokenService.hash(accessToken));
    }

    private AuthResponse issueToken(CampusUser user) {
        String token = tokenService.createToken();
        Instant expiresAt = Instant.now().plusSeconds(tokenTtlHours * 3600);
        authRepository.insertSession(tokenService.hash(token), user.getId(), expiresAt);
        AuthResponse.UserResponse responseUser =
                new AuthResponse.UserResponse(user.getId(), user.getEmail(), user.getFullName());
        return new AuthResponse(token, "Bearer", expiresAt, responseUser);
    }
}
