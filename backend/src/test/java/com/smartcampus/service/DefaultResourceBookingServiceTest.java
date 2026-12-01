package com.smartcampus.service;

import com.smartcampus.dto.ResourceBookingRequest;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ForbiddenException;
import com.smartcampus.model.BookingStatus;
import com.smartcampus.model.ResourceBooking;
import com.smartcampus.model.ResourceType;
import com.smartcampus.repository.ResourceBookingRepository;
import com.smartcampus.repository.ResourceBookingRepository.ResourceInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultResourceBookingServiceTest {
    private static final String USER_ID = "00000000-0000-4000-8000-000000000001";
    private static final LocalDate DATE = LocalDate.of(2030, 6, 15);
    private static final LocalDateTime START = DATE.atTime(10, 0);
    private static final LocalDateTime END = DATE.atTime(11, 0);

    @Mock
    private ResourceBookingRepository repository;

    @InjectMocks
    private DefaultResourceBookingService service;

    @Test
    void createsBookingAfterLockingAndCheckingAvailability() {
        ResourceBookingRequest request = request(ResourceType.CLASSROOM, 4001);
        ResourceBooking created = booking(BookingStatus.PENDING);
        when(repository.lockResource(ResourceType.CLASSROOM, 4001))
                .thenReturn(Optional.of(new ResourceInfo(4001, "SCI-204", "AVAILABLE",
                        "CLASSROOM", "CLASSROOM")));
        when(repository.insert(USER_ID, ResourceType.CLASSROOM, 4001,
                START, END, "Project presentation")).thenReturn(created);

        ResourceBooking result = service.create(USER_ID, request);

        assertEquals(created, result);
        InOrder order = inOrder(repository);
        order.verify(repository).lockBookingWrites();
        order.verify(repository).lockResource(ResourceType.CLASSROOM, 4001);
        order.verify(repository).hasOverlappingBooking(ResourceType.CLASSROOM, 4001, START, END, null);
        order.verify(repository).insert(USER_ID, ResourceType.CLASSROOM, 4001,
                START, END, "Project presentation");
    }

    @Test
    void refusesOverlappingBookingBeforeInsert() {
        when(repository.lockResource(ResourceType.CLASSROOM, 4001))
                .thenReturn(Optional.of(new ResourceInfo(4001, "SCI-204", "AVAILABLE",
                        "CLASSROOM", "CLASSROOM")));
        when(repository.hasOverlappingBooking(ResourceType.CLASSROOM, 4001, START, END, null))
                .thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.create(USER_ID, request(ResourceType.CLASSROOM, 4001)));

        verify(repository, never()).insert(USER_ID, ResourceType.CLASSROOM, 4001,
                START, END, "Project presentation");
    }

    @Test
    void mapsSeminarHallsToClassroomRecordsAndRejectsMismatchedTypes() {
        when(repository.lockResource(ResourceType.SEMINAR_HALL, 4001))
                .thenReturn(Optional.of(new ResourceInfo(4001, "AUD-1", "AVAILABLE",
                        "CLASSROOM", "AUDITORIUM")));
        when(repository.hasOverlappingBooking(ResourceType.SEMINAR_HALL, 4001, START, END, null))
                .thenReturn(false);

        service.create(USER_ID, request(ResourceType.SEMINAR_HALL, 4001));

        verify(repository).insert(USER_ID, ResourceType.SEMINAR_HALL, 4001,
                START, END, "Project presentation");

        when(repository.lockResource(ResourceType.CLASSROOM, 4001))
                .thenReturn(Optional.of(new ResourceInfo(4001, "AUD-1", "AVAILABLE",
                        "CLASSROOM", "AUDITORIUM")));
        assertThrows(IllegalArgumentException.class,
                () -> service.create(USER_ID, request(ResourceType.CLASSROOM, 4001)));
    }

    @Test
    void doesNotApproveAConflictingPendingBooking() {
        when(repository.findById(9001)).thenReturn(Optional.of(booking(BookingStatus.PENDING)));
        when(repository.lockResource(ResourceType.CLASSROOM, 4001))
                .thenReturn(Optional.of(new ResourceInfo(4001, "SCI-204", "AVAILABLE",
                        "CLASSROOM", "CLASSROOM")));
        when(repository.hasOverlappingBooking(ResourceType.CLASSROOM, 4001, START, END, 9001L))
                .thenReturn(true);

        assertThrows(ConflictException.class, () -> service.approve(9001, "reviewer-id"));

        verify(repository, never()).changeStatus(9001, BookingStatus.APPROVED, "reviewer-id");
    }

    @Test
    void rejectsPendingBookingAndRecordsReviewer() {
        ResourceBooking pending = booking(BookingStatus.PENDING);
        ResourceBooking rejected = booking(BookingStatus.REJECTED);
        when(repository.findById(9001))
                .thenReturn(Optional.of(pending))
                .thenReturn(Optional.of(rejected));
        when(repository.changeStatus(9001, BookingStatus.REJECTED, "reviewer-id")).thenReturn(true);

        ResourceBooking result = service.reject(9001, "reviewer-id");

        assertEquals(BookingStatus.REJECTED, result.status());
        verify(repository).changeStatus(9001, BookingStatus.REJECTED, "reviewer-id");
    }

    @Test
    void preventsOwnersFromChangingAnotherUsersBooking() {
        when(repository.findById(9001)).thenReturn(Optional.of(booking(BookingStatus.PENDING)));

        assertThrows(ForbiddenException.class,
                () -> service.update(9001, "another-user", request(ResourceType.CLASSROOM, 4001)));
    }

    private ResourceBookingRequest request(ResourceType type, long resourceId) {
        return new ResourceBookingRequest(resourceId, type, DATE,
                LocalTime.of(10, 0), LocalTime.of(11, 0), " Project presentation ");
    }

    private ResourceBooking booking(BookingStatus status) {
        return new ResourceBooking(9001, USER_ID, 4001, ResourceType.CLASSROOM, "SCI-204",
                DATE, LocalTime.of(10, 0), LocalTime.of(11, 0), "Project presentation",
                status, null, null, DATE.atStartOfDay().toInstant(java.time.ZoneOffset.UTC),
                DATE.atStartOfDay().toInstant(java.time.ZoneOffset.UTC));
    }
}
