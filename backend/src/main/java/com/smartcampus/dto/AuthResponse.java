package com.smartcampus.dto;

import java.time.Instant;

public record AuthResponse(String accessToken, String tokenType, Instant expiresAt, UserResponse user) {
    public record UserResponse(String id, String email, String fullName) {
    }
}
