package com.smartcampus.model;

import java.time.Instant;
import java.time.LocalDate;

public record Student(
        long id,
        String studentId,
        String name,
        String email,
        String course,
        int yearOfStudy,
        String status,
        LocalDate admissionDate,
        Instant createdAt,
        Instant updatedAt) {
}
