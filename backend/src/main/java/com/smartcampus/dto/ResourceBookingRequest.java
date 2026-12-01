package com.smartcampus.dto;

import com.smartcampus.model.ResourceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record ResourceBookingRequest(
        @NotNull @Positive Long resourceId,
        @NotNull ResourceType resourceType,
        @NotNull LocalDate bookingDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @NotBlank @Size(max = 500) String purpose) {
}
