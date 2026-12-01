package com.smartcampus.service;

import com.smartcampus.exception.ConflictException;
import com.smartcampus.model.CampusModule;
import com.smartcampus.model.CampusRecord;
import com.smartcampus.repository.CampusRecordRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CampusRecordValidatorTest {
    @Mock
    private CampusRecordRepository repository;

    @InjectMocks
    private CampusRecordValidator validator;

    @Test
    void rejectsOverlappingPendingBookingsForTheSameResource() {
        CampusRecord existing = booking("booking-1", "10:00 - 12:00", "Pending");
        when(repository.findAll(CampusModule.BOOKINGS, null)).thenReturn(List.of(existing));

        assertThrows(ConflictException.class,
                () -> validator.validateBookingAvailability(bookingFields("11:30 - 13:00", "Approved"), null));
    }

    @Test
    void allowsBackToBackBookingsForTheSameResource() {
        CampusRecord existing = booking("booking-1", "10:00 - 12:00", "Approved");
        when(repository.findAll(CampusModule.BOOKINGS, null)).thenReturn(List.of(existing));

        assertDoesNotThrow(
                () -> validator.validateBookingAvailability(bookingFields("12:00 - 13:00", "Pending"), null));
    }

    @Test
    void allowsBookingThatEndsBeforeAnExistingBookingStarts() {
        CampusRecord existing = booking("booking-1", "10:00 - 12:00", "Approved");
        when(repository.findAll(CampusModule.BOOKINGS, null)).thenReturn(List.of(existing));

        assertDoesNotThrow(
                () -> validator.validateBookingAvailability(bookingFields("08:00 - 09:00", "Pending"), null));
    }

    @Test
    void rejectsNonIntegerClassroomCapacity() {
        Map<String, Object> classroom = Map.of(
                "name", "North Hall 204",
                "building", "North Hall",
                "capacity", 40.5,
                "type", "Seminar room",
                "status", "Available");

        assertThrows(IllegalArgumentException.class,
                () -> validator.validate(CampusModule.CLASSROOMS, classroom, null));
    }

    @Test
    void acceptsAuditoriumAsAClassroomType() {
        Map<String, Object> classroom = Map.of(
                "name", "Innovation Auditorium",
                "building", "Innovation Center",
                "capacity", 220,
                "type", "Auditorium",
                "status", "Available");

        assertDoesNotThrow(() -> validator.validate(CampusModule.CLASSROOMS, classroom, null));
    }

    private CampusRecord booking(String id, String time, String status) {
        return new CampusRecord(id, CampusModule.BOOKINGS, bookingFields(time, status),
                Instant.now(), Instant.now());
    }

    private Map<String, Object> bookingFields(String time, String status) {
        return Map.of(
                "resource", "North Hall 204",
                "date", "2026-12-02",
                "time", time,
                "requestedBy", "Test User",
                "purpose", "Testing",
                "status", status);
    }
}
