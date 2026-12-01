package com.smartcampus.dto;

import java.time.Instant;

public record FacultyResponse(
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
