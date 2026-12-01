package com.smartcampus.model;

import java.time.LocalDate;
import java.time.LocalTime;

public record BookingAvailability(
        long resourceId,
        ResourceType resourceType,
        LocalDate bookingDate,
        LocalTime startTime,
        LocalTime endTime,
        boolean available,
        String message) {
}
