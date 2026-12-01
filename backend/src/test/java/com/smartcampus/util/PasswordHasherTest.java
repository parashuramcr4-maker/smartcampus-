package com.smartcampus.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {
    private final PasswordHasher passwordHasher = new PasswordHasher();

    @Test
    void storesSaltedHashesAndVerifiesPasswords() {
        String encoded = passwordHasher.hash("CampusPass123");

        assertNotEquals("CampusPass123", encoded);
        assertTrue(passwordHasher.matches("CampusPass123", encoded));
        assertFalse(passwordHasher.matches("IncorrectPass123", encoded));
    }

    @Test
    void verifiesTheSampleAccountPasswordHashInDatabaseScript() {
        assertTrue(passwordHasher.matches("CampusDemo#2026",
                "3-G6nUz1nWXxpCzy_YHR9w:pmnNSAMYOGbBzuQBjleH8dYTQLtSwGDx6GWRoX8ZQ70"));
    }
}
