package com.smartcampus.config;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DatabaseStartupCheckTest {
    @Test
    void startsWhenTheDatabaseIsReachable() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);

        assertDoesNotThrow(() -> new DatabaseStartupCheck(jdbcTemplate).run(null));
    }

    @Test
    void failsStartupWithActionableMessageWhenTheDatabaseIsUnavailable() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class))
                .thenThrow(new DataAccessResourceFailureException("Connection refused"));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new DatabaseStartupCheck(jdbcTemplate).run(null));

        assertTrue(error.getMessage().contains("localhost:3306"));
        assertTrue(error.getMessage().contains("DB_USERNAME and DB_PASSWORD"));
        assertTrue(error.getCause() instanceof DataAccessResourceFailureException);
    }
}
