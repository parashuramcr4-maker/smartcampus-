package com.smartcampus.service;

import com.smartcampus.dto.FacultyRequest;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.repository.FacultyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultFacultyServiceTest {
    @Mock
    private FacultyRepository repository;

    @InjectMocks
    private DefaultFacultyService service;

    @Test
    void rejectsDuplicateEmployeeNumberBeforeInsert() {
        when(repository.existsByEmployeeNumber("FAC-001", null)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.create(facultyRequest()));

        verify(repository, never()).insert(any());
    }

    @Test
    void rejectsDuplicateFacultyEmailBeforeInsert() {
        when(repository.existsByEmail("taylor@example.edu", null)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.create(facultyRequest()));

        verify(repository, never()).insert(any());
    }

    private FacultyRequest facultyRequest() {
        return new FacultyRequest("FAC-001", "Taylor Reed", "taylor@example.edu",
                "Computer Science", "Lecturer", null, "Active");
    }
}
