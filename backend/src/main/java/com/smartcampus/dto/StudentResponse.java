package com.smartcampus.dto;

import java.time.Instant;
import java.time.LocalDate;

public record StudentResponse(
        long id,
        String studentId,
        String name,
        String email,
        String course,
        String year,
        String status,
        LocalDate admissionDate,
        Instant createdAt,
        Instant updatedAt) {
}
