package com.smartcampus.service;

import com.smartcampus.model.CampusModule;
import com.smartcampus.model.CampusRecord;
import com.smartcampus.model.BookingStatus;
import com.smartcampus.model.ResourceBooking;
import com.smartcampus.repository.CampusRecordRepository;
import com.smartcampus.repository.FacultyRepository;
import com.smartcampus.repository.StudentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class DefaultCampusInsightsService implements CampusInsightsService {
    private static final List<String> REPORT_PERIODS = List.of("week", "month", "semester", "year");
    private final CampusRecordRepository repository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final ResourceBookingService bookingService;

    public DefaultCampusInsightsService(CampusRecordRepository repository,
                                        StudentRepository studentRepository,
                                        FacultyRepository facultyRepository,
                                        ResourceBookingService bookingService) {
        this.repository = repository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.bookingService = bookingService;
    }

    @Override
    public Map<String, Object> dashboard() {
        Map<String, Long> counts = allModuleCounts();
        List<ResourceBooking> bookings = bookingService.findAll(null, null, null, null, null);
        List<CampusRecord> events = repository.findAll(CampusModule.EVENTS, null);
        List<CampusRecord> notifications = repository.findAll(CampusModule.NOTIFICATIONS, null);
        // Collections, streams, and predicate lambdas aggregate dashboard statistics without mutable counters.
        long activeStudents = studentRepository.findAll().stream()
                .filter(student -> "ACTIVE".equalsIgnoreCase(student.status())).count();
        long pendingBookings = bookings.stream()
                .filter(record -> record.status() == BookingStatus.PENDING).count();
        long upcomingEvents = events.stream()
                .filter(record -> isUpcoming(text(record, "date"))).count();
        long unreadNotifications = notifications.stream()
                .filter(record -> Boolean.FALSE.equals(record.getFields().get("read"))
                        || "false".equalsIgnoreCase(text(record, "read"))).count();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("generatedAt", Instant.now());
        response.put("moduleCounts", counts);
        response.put("totalRecords", counts.values().stream().mapToLong(Long::longValue).sum());
        response.put("activeStudents", activeStudents);
        response.put("pendingBookings", pendingBookings);
        response.put("upcomingEvents", upcomingEvents);
        response.put("unreadNotifications", unreadNotifications);
        return response;
    }

    @Override
    public Map<String, Object> report(String period) {
        String normalizedPeriod = period == null ? "month" : period.toLowerCase(Locale.ROOT);
        if (!REPORT_PERIODS.contains(normalizedPeriod)) {
            throw new IllegalArgumentException("period must be week, month, semester, or year");
        }
        LocalDate firstDate = switch (normalizedPeriod) {
            case "week" -> LocalDate.now().minusWeeks(1);
            case "month" -> LocalDate.now().withDayOfMonth(1);
            case "semester" -> LocalDate.now().minusMonths(6);
            case "year" -> LocalDate.now().minusYears(1);
            default -> throw new IllegalStateException("Validated report period is unsupported");
        };
        Map<String, Long> counts = new LinkedHashMap<>();
        for (CampusModule module : CampusModule.values()) {
            counts.put(module.apiName(), countCreatedSince(module, firstDate));
        }
        List<ResourceBooking> bookings = bookingService.findAll(null, null, null, null, null).stream()
                .filter(record -> !record.createdAt().atZone(ZoneOffset.UTC).toLocalDate().isBefore(firstDate))
                .toList();
        Map<String, Long> bookingStatuses = new LinkedHashMap<>();
        bookingStatuses.put("pending", bookings.stream()
                .filter(record -> record.status() == BookingStatus.PENDING).count());
        bookingStatuses.put("approved", bookings.stream()
                .filter(record -> record.status() == BookingStatus.APPROVED).count());
        bookingStatuses.put("declined", bookings.stream()
                .filter(record -> record.status() == BookingStatus.REJECTED).count());
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("period", normalizedPeriod);
        response.put("generatedAt", Instant.now());
        response.put("moduleCounts", counts);
        response.put("totalRecords", counts.values().stream().mapToLong(Long::longValue).sum());
        response.put("bookingStatuses", bookingStatuses);
        return response;
    }

    private Map<String, Long> allModuleCounts() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (CampusModule module : CampusModule.values()) {
            counts.put(module.apiName(), 0L);
        }
        counts.putAll(repository.countByModule());
        counts.put("bookings", (long) bookingService.findAll(null, null, null, null, null).size());
        counts.put(CampusModule.STUDENTS.apiName(), (long) studentRepository.findAll().size());
        counts.put(CampusModule.FACULTY.apiName(), (long) facultyRepository.findAll().size());
        return counts;
    }

    private long countCreatedSince(CampusModule module, LocalDate firstDate) {
        return switch (module) {
            case STUDENTS -> studentRepository.findAll().stream()
                    .filter(student -> !student.createdAt().atZone(ZoneOffset.UTC).toLocalDate().isBefore(firstDate))
                    .count();
            case FACULTY -> facultyRepository.findAll().stream()
                    .filter(faculty -> !faculty.createdAt().atZone(ZoneOffset.UTC).toLocalDate().isBefore(firstDate))
                    .count();
            case BOOKINGS -> bookingService.findAll(null, null, null, null, null).stream()
                    .filter(booking -> !booking.createdAt().atZone(ZoneOffset.UTC)
                            .toLocalDate().isBefore(firstDate))
                    .count();
            default -> repository.findAll(module, null).stream()
                    .filter(record -> !record.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate().isBefore(firstDate))
                    .count();
        };
    }

    private String text(CampusRecord record, String field) {
        Object value = record.getFields().get(field);
        return value == null ? "" : value.toString();
    }

    private boolean isUpcoming(String dateValue) {
        try {
            return !LocalDate.parse(dateValue).isBefore(LocalDate.now());
        } catch (DateTimeParseException exception) {
            return false;
        }
    }
}
