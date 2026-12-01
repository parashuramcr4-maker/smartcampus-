package com.smartcampus.repository;

import com.smartcampus.model.CampusUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcAuthRepository implements AuthRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcAuthRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<CampusUser> findByEmail(String email) {
        List<CampusUser> users = jdbcTemplate.query("""
                SELECT id, email, full_name, password_hash, status
                FROM users WHERE email = ?
                """, (resultSet, rowNumber) -> new CampusUser(
                resultSet.getString("id"),
                resultSet.getString("email"),
                resultSet.getString("full_name"),
                resultSet.getString("password_hash"),
                resultSet.getString("status")), email);
        return users.stream().findFirst();
    }

    @Override
    public Optional<CampusUser> findById(String id) {
        List<CampusUser> users = jdbcTemplate.query("""
                SELECT id, email, full_name, password_hash, status
                FROM users WHERE id = ?
                """, (resultSet, rowNumber) -> new CampusUser(
                resultSet.getString("id"),
                resultSet.getString("email"),
                resultSet.getString("full_name"),
                resultSet.getString("password_hash"),
                resultSet.getString("status")), id);
        return users.stream().findFirst();
    }

    @Override
    public void insertUser(CampusUser user) {
        jdbcTemplate.update("""
                INSERT INTO users (id, email, full_name, password_hash, created_at, updated_at)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6))
                """, user.getId(), user.getEmail(), user.getFullName(), user.getPasswordHash());
    }

    @Override
    public void insertSession(String tokenHash, String userId, Instant expiresAt) {
        jdbcTemplate.update("""
                INSERT INTO auth_sessions (token_hash, user_id, expires_at, created_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP(6))
                """, tokenHash, userId, Timestamp.from(expiresAt));
    }

    @Override
    public Optional<String> findActiveUserId(String tokenHash) {
        List<String> users = jdbcTemplate.query("""
                SELECT user_id FROM auth_sessions
                WHERE token_hash = ? AND expires_at > CURRENT_TIMESTAMP(6)
                """, (resultSet, rowNumber) -> resultSet.getString("user_id"), tokenHash);
        return users.stream().findFirst();
    }

    @Override
    public void revokeSession(String tokenHash) {
        jdbcTemplate.update("DELETE FROM auth_sessions WHERE token_hash = ?", tokenHash);
    }
}
