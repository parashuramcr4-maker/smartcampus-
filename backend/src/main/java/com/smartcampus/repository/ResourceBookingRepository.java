package com.smartcampus.repository;

import com.smartcampus.model.BookingStatus;
import com.smartcampus.model.BookableResource;
import com.smartcampus.model.ResourceBooking;
import com.smartcampus.model.ResourceType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ResourceBookingRepository {
    record ResourceInfo(long id, String name, String status, String category, String subtype) {
    }

    void lockBookingWrites();

    List<BookableResource> findResources();

    Optional<ResourceInfo> lockResource(ResourceType resourceType, long resourceId);

    boolean hasOverlappingBooking(ResourceType resourceType, long resourceId,
                                  LocalDateTime start, LocalDateTime end, Long excludedBookingId);

    List<ResourceBooking> findAll(ResourceType resourceType, Long resourceId, LocalDate bookingDate,
                                  BookingStatus status, String userId);

    Optional<ResourceBooking> findById(long id);

    ResourceBooking insert(String userId, ResourceType resourceType, long resourceId,
                           LocalDateTime start, LocalDateTime end, String purpose);

    Optional<ResourceBooking> update(long id, ResourceType resourceType, long resourceId,
                                     LocalDateTime start, LocalDateTime end, String purpose);

    boolean changeStatus(long id, BookingStatus status, String reviewedBy);

    boolean cancel(long id);

    boolean deletePending(long id);
}
