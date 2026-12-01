package com.smartcampus.controller;

import com.smartcampus.exception.ConflictException;
import com.smartcampus.repository.AuthRepository;
import com.smartcampus.service.StudentService;
import com.smartcampus.util.AccessTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudentController.class)
@AutoConfigureMockMvc(addFilters = false)
class StudentControllerTest {
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final String VALID_REQUEST = """
            {"name":"Jane Doe","studentId":"STU-2026-0001","email":"jane@example.edu",
             "course":"Computer Science","year":"1st Year","status":"Active"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private AuthRepository authRepository;

    @MockitoBean
    private AccessTokenService accessTokenService;

    @Test
    void listsStudents() throws Exception {
        when(studentService.findAll()).thenReturn(List.of(student()));

        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value("STU-2026-0001"));
    }

    @Test
    void getsStudentById() throws Exception {
        when(studentService.findById(1001)).thenReturn(student());

        mockMvc.perform(get("/api/students/1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1001))
                .andExpect(jsonPath("$.year").value("1st Year"));
    }

    @Test
    void searchesStudentsByName() throws Exception {
        when(studentService.searchByName("Jane")).thenReturn(List.of(student()));

        mockMvc.perform(get("/api/students/search").param("name", "Jane"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Jane Doe"));
    }

    @Test
    void createsStudent() throws Exception {
        when(studentService.create(any())).thenReturn(student());

        mockMvc.perform(post("/api/students").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.email").value("jane@example.edu"));
    }

    @Test
    void updatesStudent() throws Exception {
        when(studentService.update(1001, requestStudent())).thenReturn(student());

        mockMvc.perform(put("/api/students/1001")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value("STU-2026-0001"));
    }

    @Test
    void deletesStudent() throws Exception {
        mockMvc.perform(delete("/api/students/1001"))
                .andExpect(status().isNoContent());
        verify(studentService).delete(1001);
    }

    @Test
    void rejectsInvalidStudentInput() throws Exception {
        String invalidRequest = """
                {"name":"","studentId":"bad id","email":"not-an-email",
                 "course":"","year":"9th Year","status":"Unknown"}
                """;

        mockMvc.perform(post("/api/students").contentType(MediaType.APPLICATION_JSON).content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").isMap());
    }

    @Test
    void returnsConflictForDuplicateStudentIdentity() throws Exception {
        when(studentService.create(any())).thenThrow(new ConflictException("Student email already exists"));

        mockMvc.perform(post("/api/students").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Student email already exists"));
    }

    private com.smartcampus.dto.StudentRequest requestStudent() {
        return new com.smartcampus.dto.StudentRequest("Jane Doe", "STU-2026-0001",
                "jane@example.edu", "Computer Science", "1st Year", "Active", null);
    }

    private com.smartcampus.dto.StudentResponse student() {
        return new com.smartcampus.dto.StudentResponse(1001, "STU-2026-0001", "Jane Doe",
                "jane@example.edu", "Computer Science", "1st Year", "Active",
                LocalDate.of(2026, 8, 20), NOW, NOW);
    }
}
