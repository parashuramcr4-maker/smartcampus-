package com.smartcampus.model;

import java.time.Instant;

public record Faculty(
        long id,
        String employeeNumber,
        String name,
        String email,
        String department,
        String role,
        String office,
        String status,
        Instant createdAt,
        Instant updatedAt) {
}
