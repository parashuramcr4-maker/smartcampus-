package com.smartcampus.service;

import com.smartcampus.dto.FacultyRequest;
import com.smartcampus.dto.FacultyResponse;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.model.Faculty;
import com.smartcampus.repository.FacultyRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DefaultFacultyService implements FacultyService {
    private final FacultyRepository facultyRepository;

    public DefaultFacultyService(FacultyRepository facultyRepository) {
        this.facultyRepository = facultyRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FacultyResponse> findAll() {
        return facultyRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FacultyResponse findById(long id) {
        return facultyRepository.findById(id).map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member was not found"));
    }

    @Override
    @Transactional
    public FacultyResponse create(FacultyRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String employeeNumber = cleanEmployeeNumber(request.employeeNumber());
        if (employeeNumber == null) {
            employeeNumber = generateEmployeeNumber();
        }
        ensureUnique(employeeNumber, email, null);
        try {
            return toResponse(facultyRepository.insert(toModel(0, employeeNumber, email, request)));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Faculty employee number or email already exists");
        }
    }

    @Override
    @Transactional
    public FacultyResponse update(long id, FacultyRequest request) {
        Faculty current = facultyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty member was not found"));
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String employeeNumber = cleanEmployeeNumber(request.employeeNumber());
        if (employeeNumber == null) {
            employeeNumber = current.employeeNumber();
        }
        ensureUnique(employeeNumber, email, id);
        try {
            Faculty updated = toModel(id, employeeNumber, email, request);
            return facultyRepository.update(updated).map(this::toResponse)
                    .orElseThrow(() -> new ResourceNotFoundException("Faculty member was not found"));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Faculty employee number or email already exists");
        }
    }

    @Override
    @Transactional
    public void delete(long id) {
        if (!facultyRepository.deleteById(id)) {
            throw new ResourceNotFoundException("Faculty member was not found");
        }
    }

    private Faculty toModel(long id, String employeeNumber, String email, FacultyRequest request) {
        return new Faculty(id, employeeNumber, request.name().trim(), email, request.department().trim(),
                request.role().trim(), cleanOptional(request.office()), normalizeStatus(request.status()),
                null, null);
    }

    private void ensureUnique(String employeeNumber, String email, Long exceptId) {
        if (facultyRepository.existsByEmployeeNumber(employeeNumber, exceptId)) {
            throw new ConflictException("Faculty employee number already exists");
        }
        if (facultyRepository.existsByEmail(email, exceptId)) {
            throw new ConflictException("Faculty email already exists");
        }
    }

    private String generateEmployeeNumber() {
        return "FAC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String cleanEmployeeNumber(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    private String cleanOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String normalizeStatus(String value) {
        return switch (value.trim().replaceAll("\\s+", "_").toUpperCase(Locale.ROOT)) {
            case "ACTIVE" -> "ACTIVE";
            case "ON_LEAVE" -> "ON_LEAVE";
            case "INACTIVE" -> "INACTIVE";
            default -> throw new IllegalArgumentException("status must be Active, On leave, or Inactive");
        };
    }

    private FacultyResponse toResponse(Faculty faculty) {
        return new FacultyResponse(faculty.id(), faculty.employeeNumber(), faculty.name(), faculty.email(),
                faculty.department(), faculty.role(), faculty.office(), prettyStatus(faculty.status()),
                faculty.createdAt(), faculty.updatedAt());
    }

    private String prettyStatus(String status) {
        return switch (status) {
            case "ON_LEAVE" -> "On leave";
            case "INACTIVE" -> "Inactive";
            default -> "Active";
        };
    }
}
