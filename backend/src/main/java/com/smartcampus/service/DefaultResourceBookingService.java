package com.smartcampus.service;

import com.smartcampus.dto.ResourceBookingRequest;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ForbiddenException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.model.BookingAvailability;
import com.smartcampus.model.BookingStatus;
import com.smartcampus.model.BookableResource;
import com.smartcampus.model.ResourceBooking;
import com.smartcampus.model.ResourceType;
import com.smartcampus.repository.ResourceBookingRepository;
import com.smartcampus.repository.ResourceBookingRepository.ResourceInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class DefaultResourceBookingService implements ResourceBookingService {
    private static final List<String> SEMINAR_ROOM_TYPES = List.of("SEMINAR_ROOM", "AUDITORIUM");
    private final ResourceBookingRepository repository;

    public DefaultResourceBookingService(ResourceBookingRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookableResource> findResources() {
        return repository.findResources();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResourceBooking> findAll(ResourceType resourceType, Long resourceId, LocalDate bookingDate,
                                         BookingStatus status, String userId) {
        return repository.findAll(resourceType, resourceId, bookingDate, status, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public ResourceBooking findById(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking was not found"));
    }

    @Override
    @Transactional
    public ResourceBooking create(String userId, ResourceBookingRequest request) {
        repository.lockBookingWrites();
        LocalDateTime[] interval = validateInterval(
                request.bookingDate(), request.startTime(), request.endTime());
        requireAvailableResource(request.resourceType(), request.resourceId());
        ensureNoOverlap(request.resourceType(), request.resourceId(), interval, null);
        return repository.insert(userId, request.resourceType(), request.resourceId(),
                interval[0], interval[1], request.purpose().trim());
    }

    @Override
    @Transactional
    public ResourceBooking update(long id, String userId, ResourceBookingRequest request) {
        repository.lockBookingWrites();
        ResourceBooking current = requireBooking(id);
        requireOwner(current, userId);
        if (current.status() != BookingStatus.PENDING) {
            throw new ConflictException("Only pending bookings can be updated");
        }
        LocalDateTime[] interval = validateInterval(
                request.bookingDate(), request.startTime(), request.endTime());
        requireAvailableResource(request.resourceType(), request.resourceId());
        ensureNoOverlap(request.resourceType(), request.resourceId(), interval, id);
        return repository.update(id, request.resourceType(), request.resourceId(),
                        interval[0], interval[1], request.purpose().trim())
                .orElseThrow(() -> new ConflictException("Booking is no longer pending"));
    }

    @Override
    @Transactional
    public ResourceBooking cancel(long id, String userId) {
        repository.lockBookingWrites();
        ResourceBooking current = requireBooking(id);
        requireOwner(current, userId);
        if (!repository.cancel(id)) {
            throw new ConflictException("Only pending or approved bookings can be cancelled");
        }
        return requireBooking(id);
    }

    @Override
    @Transactional
    public ResourceBooking approve(long id, String reviewerId) {
        repository.lockBookingWrites();
        ResourceBooking current = requirePending(id);
        requireAvailableResource(current.resourceType(), current.resourceId());
        LocalDateTime[] interval = validateInterval(
                current.bookingDate(), current.startTime(), current.endTime());
        ensureNoOverlap(current.resourceType(), current.resourceId(), interval, id);
        if (!repository.changeStatus(id, BookingStatus.APPROVED, reviewerId)) {
            throw new ConflictException("Booking is no longer pending");
        }
        return requireBooking(id);
    }

    @Override
    @Transactional
    public ResourceBooking reject(long id, String reviewerId) {
        repository.lockBookingWrites();
        requirePending(id);
        if (!repository.changeStatus(id, BookingStatus.REJECTED, reviewerId)) {
            throw new ConflictException("Booking is no longer pending");
        }
        return requireBooking(id);
    }

    @Override
    @Transactional
    public void delete(long id, String userId) {
        repository.lockBookingWrites();
        ResourceBooking current = requireBooking(id);
        requireOwner(current, userId);
        if (!repository.deletePending(id)) {
            throw new ConflictException("Only pending bookings can be deleted; cancel approved bookings instead");
        }
    }

    @Override
    @Transactional
    public BookingAvailability checkAvailability(ResourceType resourceType, long resourceId,
                                                LocalDate bookingDate, LocalTime startTime,
                                                LocalTime endTime, Long excludedBookingId) {
        LocalDateTime[] interval = validateInterval(bookingDate, startTime, endTime);
        ResourceInfo resource = requireResource(resourceType, resourceId);
        if (!"AVAILABLE".equalsIgnoreCase(resource.status())) {
            return availability(resourceType, resourceId, bookingDate, startTime, endTime,
                    false, "Resource is not currently available");
        }
        boolean overlap = repository.hasOverlappingBooking(
                resourceType, resourceId, interval[0], interval[1], excludedBookingId);
        return availability(resourceType, resourceId, bookingDate, startTime, endTime,
                !overlap, overlap ? "Resource has an overlapping pending or approved booking"
                        : "Resource is available for this time");
    }

    private ResourceBooking requireBooking(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking was not found"));
    }

    private ResourceBooking requirePending(long id) {
        ResourceBooking booking = requireBooking(id);
        if (booking.status() != BookingStatus.PENDING) {
            throw new ConflictException("Only pending bookings can be approved or rejected");
        }
        return booking;
    }

    private void requireOwner(ResourceBooking booking, String userId) {
        if (!booking.userId().equals(userId)) {
            throw new ForbiddenException("Only the booking owner can modify or cancel this booking");
        }
    }

    private void requireAvailableResource(ResourceType type, long resourceId) {
        ResourceInfo resource = requireResource(type, resourceId);
        if (!"AVAILABLE".equalsIgnoreCase(resource.status())) {
            throw new ConflictException("The selected resource is not currently available");
        }
    }

    private ResourceInfo requireResource(ResourceType type, long resourceId) {
        ResourceInfo resource = repository.lockResource(type, resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("Resource was not found"));
        boolean correctType = switch (type) {
            case CLASSROOM -> "CLASSROOM".equals(resource.category())
                    && !SEMINAR_ROOM_TYPES.contains(resource.subtype());
            case SEMINAR_HALL -> "CLASSROOM".equals(resource.category())
                    && SEMINAR_ROOM_TYPES.contains(resource.subtype());
            case LABORATORY -> "LABORATORY".equals(resource.category());
            case EQUIPMENT -> "EQUIPMENT".equals(resource.category());
        };
        if (!correctType) {
            throw new IllegalArgumentException("The selected resource does not match resourceType");
        }
        return resource;
    }

    private void ensureNoOverlap(ResourceType type, long resourceId, LocalDateTime[] interval,
                                 Long excludedBookingId) {
        if (repository.hasOverlappingBooking(type, resourceId,
                interval[0], interval[1], excludedBookingId)) {
            throw new ConflictException("This resource already has an overlapping pending or approved booking");
        }
    }

    private LocalDateTime[] validateInterval(LocalDate date, LocalTime start, LocalTime end) {
        if (date == null || start == null || end == null) {
            throw new IllegalArgumentException("bookingDate, startTime, and endTime are required");
        }
        LocalDateTime startDateTime = LocalDateTime.of(date, start);
        LocalDateTime endDateTime = LocalDateTime.of(date, end);
        if (!endDateTime.isAfter(startDateTime)) {
            throw new IllegalArgumentException("endTime must be later than startTime on the booking date");
        }
        if (startDateTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Bookings cannot be made for a time in the past");
        }
        return new LocalDateTime[]{startDateTime, endDateTime};
    }

    private BookingAvailability availability(ResourceType resourceType, long resourceId,
                                              LocalDate bookingDate, LocalTime startTime,
                                              LocalTime endTime, boolean available, String message) {
        return new BookingAvailability(resourceId, resourceType, bookingDate,
                startTime, endTime, available, message);
    }
}
