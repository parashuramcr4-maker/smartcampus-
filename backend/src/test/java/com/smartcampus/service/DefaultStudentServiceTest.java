package com.smartcampus.service;

import com.smartcampus.dto.StudentRequest;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.repository.StudentRepository;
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
class DefaultStudentServiceTest {
    @Mock
    private StudentRepository repository;

    @InjectMocks
    private DefaultStudentService service;

    @Test
    void rejectsDuplicateStudentNumberBeforeInsert() {
        when(repository.existsByStudentId("STU-001", null)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.create(studentRequest()));

        verify(repository, never()).insert(any());
    }

    @Test
    void rejectsDuplicateStudentEmailBeforeInsert() {
        when(repository.existsByEmail("jane@example.edu", null)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.create(studentRequest()));

        verify(repository, never()).insert(any());
    }

    private StudentRequest studentRequest() {
        return new StudentRequest("Jane Doe", "STU-001", "jane@example.edu",
                "Computer Science", "1st Year", "Active", null);
    }
}
