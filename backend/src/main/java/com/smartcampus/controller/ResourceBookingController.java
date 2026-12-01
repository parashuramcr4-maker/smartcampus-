package com.smartcampus.controller;

import com.smartcampus.config.BearerTokenFilter;
import com.smartcampus.dto.ResourceBookingRequest;
import com.smartcampus.model.BookingAvailability;
import com.smartcampus.model.BookingStatus;
import com.smartcampus.model.BookableResource;
import com.smartcampus.model.ResourceBooking;
import com.smartcampus.model.ResourceType;
import com.smartcampus.service.ResourceBookingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api/bookings")
public class ResourceBookingController {
    private final ResourceBookingService bookingService;

    public ResourceBookingController(ResourceBookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/resources")
    public List<BookableResource> resources() {
        return bookingService.findResources();
    }

    @GetMapping
    public List<ResourceBooking> list(
            @RequestParam(required = false) ResourceType resourceType,
            @RequestParam(required = false) @Positive Long resourceId,
            @RequestParam(required = false) LocalDate bookingDate,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) String userId) {
        return bookingService.findAll(resourceType, resourceId, bookingDate, status, userId);
    }

    @GetMapping("/availability")
    public BookingAvailability availability(
            @RequestParam @NotNull ResourceType resourceType,
            @RequestParam @Positive long resourceId,
            @RequestParam @NotNull LocalDate bookingDate,
            @RequestParam @NotNull LocalTime startTime,
            @RequestParam @NotNull LocalTime endTime,
            @RequestParam(required = false) @Positive Long excludeBookingId) {
        return bookingService.checkAvailability(
                resourceType, resourceId, bookingDate, startTime, endTime, excludeBookingId);
    }

    @GetMapping("/{id}")
    public ResourceBooking get(@PathVariable @Positive long id) {
        return bookingService.findById(id);
    }

    @PostMapping
    public ResponseEntity<ResourceBooking> create(
            @RequestAttribute(BearerTokenFilter.AUTHENTICATED_USER_ID) String userId,
            @Valid @NotNull @RequestBody ResourceBookingRequest request) {
        ResourceBooking booking = bookingService.create(userId, request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/bookings/{id}").buildAndExpand(booking.id()).toUri()).body(booking);
    }

    @PutMapping("/{id}")
    public ResourceBooking update(
            @PathVariable @Positive long id,
            @RequestAttribute(BearerTokenFilter.AUTHENTICATED_USER_ID) String userId,
            @Valid @NotNull @RequestBody ResourceBookingRequest request) {
        return bookingService.update(id, userId, request);
    }

    @PostMapping("/{id}/cancel")
    public ResourceBooking cancel(
            @PathVariable @Positive long id,
            @RequestAttribute(BearerTokenFilter.AUTHENTICATED_USER_ID) String userId) {
        return bookingService.cancel(id, userId);
    }

    @PostMapping("/{id}/approve")
    public ResourceBooking approve(
            @PathVariable @Positive long id,
            @RequestAttribute(BearerTokenFilter.AUTHENTICATED_USER_ID) String reviewerId) {
        return bookingService.approve(id, reviewerId);
    }

    @PostMapping("/{id}/reject")
    public ResourceBooking reject(
            @PathVariable @Positive long id,
            @RequestAttribute(BearerTokenFilter.AUTHENTICATED_USER_ID) String reviewerId) {
        return bookingService.reject(id, reviewerId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable @Positive long id,
            @RequestAttribute(BearerTokenFilter.AUTHENTICATED_USER_ID) String userId) {
        bookingService.delete(id, userId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
