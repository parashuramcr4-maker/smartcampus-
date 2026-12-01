package com.smartcampus.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record ResourceBooking(
        long id,
        String userId,
        long resourceId,
        ResourceType resourceType,
        String resourceName,
        LocalDate bookingDate,
        LocalTime startTime,
        LocalTime endTime,
        String purpose,
        BookingStatus status,
        String reviewedBy,
        Instant reviewedAt,
        Instant createdAt,
        Instant updatedAt) {
}
