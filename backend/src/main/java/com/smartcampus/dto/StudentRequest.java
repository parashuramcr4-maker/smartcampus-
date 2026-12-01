package com.smartcampus.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record StudentRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String studentId,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 120) String course,
        @NotBlank @Size(max = 20) @Pattern(regexp = "(?i)^(?:[1-8]|[1-8](?:st|nd|rd|th)\\s+year)$") String year,
        @NotBlank @Pattern(regexp = "(?i)^(active|on\\s+leave|on_leave|graduated)$") String status,
        @PastOrPresent LocalDate admissionDate) {
}
