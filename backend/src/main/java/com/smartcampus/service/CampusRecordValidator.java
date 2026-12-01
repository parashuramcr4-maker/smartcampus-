package com.smartcampus.service;

import com.smartcampus.exception.ConflictException;
import com.smartcampus.model.CampusModule;
import com.smartcampus.model.CampusRecord;
import com.smartcampus.repository.CampusRecordRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class CampusRecordValidator {
    private static final Pattern BOOKING_TIME = Pattern.compile(
            "^(\\d{2}:\\d{2})\\s*[-–]\\s*(\\d{2}:\\d{2})$");
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private final CampusRecordRepository repository;

    public CampusRecordValidator(CampusRecordRepository repository) {
        this.repository = repository;
    }

    public Map<String, Object> validate(CampusModule module, Map<String, Object> input, String recordId) {
        if (input == null || input.isEmpty()) {
            throw new IllegalArgumentException("A record payload is required");
        }
        if (input.size() > 50) {
            throw new IllegalArgumentException("A record cannot contain more than 50 fields");
        }
        Map<String, Object> fields = new LinkedHashMap<>(input);
        fields.remove("id");
        module.requiredFields().forEach(field -> {
            Object value = fields.get(field);
            if (value == null || value instanceof String text && text.isBlank()) {
                throw new IllegalArgumentException(field + " is required");
            }
        });
        for (Map.Entry<String, Object> field : fields.entrySet()) {
            if (field.getKey().length() > 80) {
                throw new IllegalArgumentException("Field names must be 80 characters or fewer");
            }
            if (field.getValue() instanceof String text && text.length() > 2000) {
                throw new IllegalArgumentException(field.getKey() + " must be 2000 characters or fewer");
            }
        }
        validateEmail(module, fields);
        validateNumbers(module, fields);
        validateChoices(module, fields);
        if (module == CampusModule.EVENTS || module == CampusModule.BOOKINGS) {
            parseDate(fields.get("date"), "date");
        }
        if (module == CampusModule.BOOKINGS) {
            parseBookingTime(fields.get("time"));
            validateBookingStatus(fields);
        }
        if (module == CampusModule.EVENTS) {
            parseTime(fields.get("time"), "time");
        }
        return fields;
    }

    public void validateUniqueFields(CampusModule module, Map<String, Object> fields, String recordId) {
        for (String uniqueField : module.uniqueFields()) {
            Object value = fields.get(uniqueField);
            if (value == null || value.toString().isBlank()) {
                continue;
            }
            boolean duplicate = repository.findAll(module, null).stream()
                    .filter(record -> !record.getId().equals(recordId))
                    .anyMatch(record -> equalsIgnoreCase(record.getFields().get(uniqueField), value));
            if (duplicate) {
                throw new ConflictException(uniqueField + " must be unique");
            }
        }
    }

    public void validateBookingAvailability(Map<String, Object> fields, String recordId) {
        if (!isActiveBooking(fields)) {
            return;
        }
        LocalDate date = parseDate(fields.get("date"), "date");
        LocalTime[] requestedRange = parseBookingTime(fields.get("time"));
        String resource = fields.get("resource").toString().trim();
        boolean conflict = repository.findAll(CampusModule.BOOKINGS, null).stream()
                .filter(existing -> !existing.getId().equals(recordId))
                .filter(existing -> isActiveBooking(existing.getFields()))
                .filter(existing -> resource.equalsIgnoreCase(
                        String.valueOf(existing.getFields().get("resource")).trim()))
                .filter(existing -> date.equals(parseDate(existing.getFields().get("date"), "date")))
                .map(existing -> parseBookingTime(existing.getFields().get("time")))
                .anyMatch(existingRange -> requestedRange[0].isBefore(existingRange[1])
                        && existingRange[0].isBefore(requestedRange[1]));
        if (conflict) {
            throw new ConflictException("This resource already has an overlapping pending or approved booking");
        }
    }

    private void validateEmail(CampusModule module, Map<String, Object> fields) {
        if (module == CampusModule.STUDENTS || module == CampusModule.FACULTY) {
            String email = String.valueOf(fields.get("email"));
            if (!EMAIL.matcher(email).matches()) {
                throw new IllegalArgumentException("email must be a valid email address");
            }
        }
    }

    private void validateNumbers(CampusModule module, Map<String, Object> fields) {
        for (String name : switch (module) {
            case COURSES -> new String[]{"credits", "enrolled"};
            case CLASSROOMS, LABORATORIES -> new String[]{"capacity"};
            case EQUIPMENT -> new String[]{"quantity"};
            case EVENTS -> new String[]{"attendees"};
            default -> new String[0];
        }) {
            Object value = fields.get(name);
            try {
                BigDecimal number = new BigDecimal(value.toString());
                boolean mustBePositive = name.equals("credits") || name.equals("capacity");
                boolean mustBeInteger = !name.equals("credits");
                if (number.signum() < 0) {
                    throw new IllegalArgumentException(name + " must be zero or greater");
                }
                if (mustBePositive && number.signum() == 0) {
                    throw new IllegalArgumentException(name + " must be greater than zero");
                }
                if (mustBeInteger && number.stripTrailingZeros().scale() > 0) {
                    throw new IllegalArgumentException(name + " must be a whole number");
                }
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException(name + " must be a number");
            }
        }
    }

    private void validateChoices(CampusModule module, Map<String, Object> fields) {
        switch (module) {
            case STUDENTS -> {
                validateChoice(fields, "year", "1st Year", "2nd Year", "3rd Year", "4th Year");
                validateChoice(fields, "status", "Active", "On leave", "Graduated");
            }
            case FACULTY -> validateChoice(fields, "status", "Active", "On leave");
            case CLASSROOMS -> {
                validateChoice(fields, "type", "Lecture hall", "Seminar room", "Classroom", "Auditorium");
                validateChoice(fields, "status", "Available", "In use", "Maintenance");
            }
            case LABORATORIES, EQUIPMENT ->
                    validateChoice(fields, "status", "Available", "In use", "Maintenance");
            case EVENTS -> validateChoice(fields, "category",
                    "Academic", "Community", "Career", "Arts & culture", "Sports");
            default -> {
            }
        }
    }

    private void validateChoice(Map<String, Object> fields, String field, String... allowedValues) {
        String value = fields.get(field).toString();
        for (String allowedValue : allowedValues) {
            if (allowedValue.equalsIgnoreCase(value)) {
                return;
            }
        }
        throw new IllegalArgumentException(field + " has an unsupported value");
    }

    private void validateBookingStatus(Map<String, Object> fields) {
        String status = fields.get("status").toString();
        if (!status.equalsIgnoreCase("Pending") && !status.equalsIgnoreCase("Approved")
                && !status.equalsIgnoreCase("Declined")) {
            throw new IllegalArgumentException("status must be Pending, Approved, or Declined");
        }
    }

    private boolean isActiveBooking(Map<String, Object> fields) {
        String status = String.valueOf(fields.get("status"));
        return status.equalsIgnoreCase("Pending") || status.equalsIgnoreCase("Approved");
    }

    private boolean equalsIgnoreCase(Object left, Object right) {
        return left != null && right != null
                && left.toString().trim().toLowerCase(Locale.ROOT)
                .equals(right.toString().trim().toLowerCase(Locale.ROOT));
    }

    private LocalDate parseDate(Object value, String field) {
        try {
            return LocalDate.parse(value.toString());
        } catch (DateTimeParseException | NullPointerException exception) {
            throw new IllegalArgumentException(field + " must use YYYY-MM-DD format");
        }
    }

    private LocalTime parseTime(Object value, String field) {
        try {
            return LocalTime.parse(value.toString());
        } catch (DateTimeParseException | NullPointerException exception) {
            throw new IllegalArgumentException(field + " must use HH:mm format");
        }
    }

    private LocalTime[] parseBookingTime(Object value) {
        Matcher matcher = BOOKING_TIME.matcher(value.toString().trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("time must use HH:mm - HH:mm format");
        }
        LocalTime start = parseTime(matcher.group(1), "time start");
        LocalTime end = parseTime(matcher.group(2), "time end");
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("booking end time must be after start time");
        }
        return new LocalTime[]{start, end};
    }
}
