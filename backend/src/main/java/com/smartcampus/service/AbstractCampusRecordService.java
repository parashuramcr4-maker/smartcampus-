package com.smartcampus.service;

import com.smartcampus.exception.ConflictException;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.model.CampusModule;
import com.smartcampus.model.CampusRecord;
import com.smartcampus.repository.CampusRecordRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

// Inheritance and polymorphism: concrete services inherit CRUD behavior behind the CampusRecordService abstraction.
public abstract class AbstractCampusRecordService implements CampusRecordService {
    private final CampusRecordRepository repository;
    private final CampusRecordValidator validator;

    protected AbstractCampusRecordService(CampusRecordRepository repository, CampusRecordValidator validator) {
        this.repository = repository;
        this.validator = validator;
    }

    @Override
    public List<CampusRecord> list(String moduleName, String search) {
        CampusModule module = resolveModule(moduleName);
        if (search != null && search.length() > 100) {
            throw new IllegalArgumentException("Search text must be 100 characters or fewer");
        }
        return repository.findAll(module, search);
    }

    @Override
    public CampusRecord get(String moduleName, String id) {
        CampusModule module = resolveModule(moduleName);
        return repository.findById(module, requireId(id))
                .orElseThrow(() -> new ResourceNotFoundException("Campus record was not found"));
    }

    @Override
    @Transactional
    public CampusRecord create(String moduleName, Map<String, Object> input) {
        CampusModule module = resolveModule(moduleName);
        lockBookingWrites(module);
        Map<String, Object> fields = validator.validate(module, input, null);
        validator.validateUniqueFields(module, fields, null);
        if (module == CampusModule.BOOKINGS) {
            validator.validateBookingAvailability(fields, null);
        }
        return repository.insert(module, fields);
    }

    @Override
    @Transactional
    public CampusRecord update(String moduleName, String id, Map<String, Object> input) {
        CampusModule module = resolveModule(moduleName);
        lockBookingWrites(module);
        String recordId = requireId(id);
        if (repository.findById(module, recordId).isEmpty()) {
            throw new ResourceNotFoundException("Campus record was not found");
        }
        Map<String, Object> fields = validator.validate(module, input, recordId);
        validator.validateUniqueFields(module, fields, recordId);
        if (module == CampusModule.BOOKINGS) {
            validator.validateBookingAvailability(fields, recordId);
        }
        return repository.update(module, recordId, fields)
                .orElseThrow(() -> new ResourceNotFoundException("Campus record was not found"));
    }

    @Override
    @Transactional
    public void delete(String moduleName, String id) {
        CampusModule module = resolveModule(moduleName);
        lockBookingWrites(module);
        if (!repository.delete(module, requireId(id))) {
            throw new ResourceNotFoundException("Campus record was not found");
        }
    }

    @Override
    @Transactional
    public CampusRecord registerForEvent(String eventId, String userId) {
        String recordId = requireId(eventId);
        repository.findById(CampusModule.EVENTS, recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Campus event was not found"));
        try {
            repository.insertEventRegistration(recordId, userId);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("You are already registered for this event");
        }
        if (!repository.incrementEventAttendees(recordId)) {
            throw new ResourceNotFoundException("Campus event was not found");
        }
        return repository.findById(CampusModule.EVENTS, recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Campus event was not found"));
    }

    private CampusModule resolveModule(String moduleName) {
        try {
            return CampusModule.fromApiName(moduleName);
        } catch (IllegalArgumentException exception) {
            throw new ResourceNotFoundException("Unknown campus module");
        }
    }

    private String requireId(String id) {
        if (id == null || id.isBlank() || id.length() > 36) {
            throw new IllegalArgumentException("A valid record ID is required");
        }
        return id;
    }

    private void lockBookingWrites(CampusModule module) {
        if (module == CampusModule.BOOKINGS) {
            repository.lockBookingWrites();
        }
    }
}
