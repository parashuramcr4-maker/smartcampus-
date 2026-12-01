package com.smartcampus.repository;

import com.smartcampus.model.CampusUser;

import java.time.Instant;
import java.util.Optional;

public interface AuthRepository {
    Optional<CampusUser> findByEmail(String email);

    Optional<CampusUser> findById(String id);

    void insertUser(CampusUser user);

    void insertSession(String tokenHash, String userId, Instant expiresAt);

    Optional<String> findActiveUserId(String tokenHash);

    void revokeSession(String tokenHash);
}
