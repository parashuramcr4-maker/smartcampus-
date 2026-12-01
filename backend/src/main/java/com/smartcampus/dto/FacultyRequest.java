package com.smartcampus.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record FacultyRequest(
        @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]*$") String employeeNumber,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 120) String department,
        @NotBlank @Size(max = 100) String role,
        @Size(max = 100) String office,
        @NotBlank @Pattern(regexp = "(?i)^(active|on\\s+leave|on_leave|inactive)$") String status) {
}
