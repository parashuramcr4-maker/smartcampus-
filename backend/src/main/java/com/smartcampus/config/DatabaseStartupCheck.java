package com.smartcampus.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseStartupCheck implements ApplicationRunner {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseStartupCheck.class);
    private final JdbcTemplate jdbcTemplate;

    public DatabaseStartupCheck(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            if (!Integer.valueOf(1).equals(result)) {
                throw new IllegalStateException("MySQL connection check returned an unexpected result");
            }
            logger.info("Connected to MySQL database smart_campus_db");
        } catch (DataAccessException exception) {
            throw new IllegalStateException(
                    "Cannot connect to MySQL at localhost:3306. Check that MySQL is running, "
                            + "DB_USERNAME and DB_PASSWORD are correct, and the user can access smart_campus_db.",
                    exception);
        }
    }
}
