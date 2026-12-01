package com.smartcampus.service;

import com.smartcampus.dto.StudentRequest;
import com.smartcampus.dto.StudentResponse;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.model.Student;
import com.smartcampus.repository.StudentRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DefaultStudentService implements StudentService {
    private static final Pattern YEAR = Pattern.compile("^(?:([1-8])|([1-8])(st|nd|rd|th)\\s+year)$");
    private final StudentRepository studentRepository;

    public DefaultStudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponse> findAll() {
        return studentRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse findById(long id) {
        return studentRepository.findById(id).map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Student was not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponse> searchByName(String name) {
        String query = name == null ? "" : name.trim();
        if (query.isEmpty()) {
            return findAll();
        }
        if (query.length() > 120) {
            throw new IllegalArgumentException("name must be 120 characters or fewer");
        }
        return studentRepository.searchByName(query).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public StudentResponse create(StudentRequest request) {
        int year = parseYear(request.year());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        ensureUnique(request.studentId(), email, null);
        Student candidate = new Student(0, request.studentId().trim(), request.name().trim(), email,
                request.course().trim(), year, normalizeStatus(request.status()),
                request.admissionDate() == null ? LocalDate.now() : request.admissionDate(),
                null, null);
        try {
            return toResponse(studentRepository.insert(candidate));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Student ID or email already exists");
        }
    }

    @Override
    @Transactional
    public StudentResponse update(long id, StudentRequest request) {
        Student current = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student was not found"));
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        ensureUnique(request.studentId(), email, id);
        Student candidate = new Student(id, request.studentId().trim(), request.name().trim(), email,
                request.course().trim(), parseYear(request.year()), normalizeStatus(request.status()),
                request.admissionDate() == null ? current.admissionDate() : request.admissionDate(),
                current.createdAt(), current.updatedAt());
        try {
            return studentRepository.update(candidate).map(this::toResponse)
                    .orElseThrow(() -> new ResourceNotFoundException("Student was not found"));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Student ID or email already exists");
        }
    }

    @Override
    @Transactional
    public void delete(long id) {
        if (!studentRepository.deleteById(id)) {
            throw new ResourceNotFoundException("Student was not found");
        }
    }

    private void ensureUnique(String studentId, String email, Long exceptId) {
        if (studentRepository.existsByStudentId(studentId.trim(), exceptId)) {
            throw new ConflictException("Student ID already exists");
        }
        if (studentRepository.existsByEmail(email, exceptId)) {
            throw new ConflictException("Student email already exists");
        }
    }

    private int parseYear(String value) {
        Matcher matcher = YEAR.matcher(value.trim().toLowerCase(Locale.ROOT));
        if (!matcher.matches()) {
            throw new IllegalArgumentException("year must be from 1 to 8, such as '3rd Year'");
        }
        String number = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
        int year = Integer.parseInt(number);
        if (matcher.group(3) != null && !suffixFor(year).equals(matcher.group(3))) {
            throw new IllegalArgumentException("year has an invalid ordinal suffix");
        }
        return year;
    }

    private String normalizeStatus(String value) {
        return switch (value.trim().replaceAll("\\s+", "_").toUpperCase(Locale.ROOT)) {
            case "ACTIVE" -> "ACTIVE";
            case "ON_LEAVE" -> "ON_LEAVE";
            case "GRADUATED" -> "GRADUATED";
            default -> throw new IllegalArgumentException("status must be Active, On leave, or Graduated");
        };
    }

    private StudentResponse toResponse(Student student) {
        return new StudentResponse(student.id(), student.studentId(), student.name(), student.email(),
                student.course(), student.yearOfStudy() + suffixFor(student.yearOfStudy()) + " Year",
                prettyStatus(student.status()), student.admissionDate(), student.createdAt(), student.updatedAt());
    }

    private String prettyStatus(String status) {
        return switch (status) {
            case "ON_LEAVE" -> "On leave";
            case "GRADUATED" -> "Graduated";
            default -> "Active";
        };
    }

    private String suffixFor(int year) {
        if (year == 1) return "st";
        if (year == 2) return "nd";
        if (year == 3) return "rd";
        return "th";
    }
}
