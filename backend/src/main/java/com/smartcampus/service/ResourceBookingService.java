package com.smartcampus.service;

import com.smartcampus.model.BookingAvailability;
import com.smartcampus.model.BookingStatus;
import com.smartcampus.model.BookableResource;
import com.smartcampus.model.ResourceBooking;
import com.smartcampus.model.ResourceType;
import com.smartcampus.dto.ResourceBookingRequest;

import java.time.LocalDate;
import java.util.List;

public interface ResourceBookingService {
    List<BookableResource> findResources();

    List<ResourceBooking> findAll(ResourceType resourceType, Long resourceId, LocalDate bookingDate,
                                  BookingStatus status, String userId);

    ResourceBooking findById(long id);

    ResourceBooking create(String userId, ResourceBookingRequest request);

    ResourceBooking update(long id, String userId, ResourceBookingRequest request);

    ResourceBooking cancel(long id, String userId);

    ResourceBooking approve(long id, String reviewerId);

    ResourceBooking reject(long id, String reviewerId);

    void delete(long id, String userId);

    BookingAvailability checkAvailability(ResourceType resourceType, long resourceId,
                                          LocalDate bookingDate, java.time.LocalTime startTime,
                                          java.time.LocalTime endTime, Long excludedBookingId);
}
