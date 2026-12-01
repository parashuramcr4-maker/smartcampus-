package com.smartcampus.controller;

import com.smartcampus.dto.FacultyRequest;
import com.smartcampus.dto.FacultyResponse;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.repository.AuthRepository;
import com.smartcampus.service.FacultyService;
import com.smartcampus.util.AccessTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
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

@WebMvcTest(FacultyController.class)
@AutoConfigureMockMvc(addFilters = false)
class FacultyControllerTest {
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");
    private static final String VALID_REQUEST = """
            {"name":"Dr. Taylor Reed","email":"taylor.reed@example.edu",
             "department":"Computer Science","role":"Assistant Professor",
             "office":"North Hall 410","status":"Active"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FacultyService facultyService;

    @MockitoBean
    private AuthRepository authRepository;

    @MockitoBean
    private AccessTokenService accessTokenService;

    @Test
    void listsFaculty() throws Exception {
        when(facultyService.findAll()).thenReturn(List.of(faculty()));

        mockMvc.perform(get("/api/faculty"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].employeeNumber").value("FAC-003"));
    }

    @Test
    void getsFacultyById() throws Exception {
        when(facultyService.findById(2003)).thenReturn(faculty());

        mockMvc.perform(get("/api/faculty/2003"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.department").value("Computer Science"));
    }

    @Test
    void createsFaculty() throws Exception {
        when(facultyService.create(any())).thenReturn(faculty());

        mockMvc.perform(post("/api/faculty").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.role").value("Assistant Professor"));
    }

    @Test
    void updatesFaculty() throws Exception {
        when(facultyService.update(2003, requestFaculty())).thenReturn(faculty());

        mockMvc.perform(put("/api/faculty/2003")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeNumber").value("FAC-003"));
    }

    @Test
    void deletesFaculty() throws Exception {
        mockMvc.perform(delete("/api/faculty/2003"))
                .andExpect(status().isNoContent());
        verify(facultyService).delete(2003);
    }

    @Test
    void rejectsInvalidFacultyInput() throws Exception {
        String invalidRequest = """
                {"name":"","email":"invalid","department":"","role":"",
                 "office":"%s","status":"Unknown"}
                """.formatted("x".repeat(120));

        mockMvc.perform(post("/api/faculty").contentType(MediaType.APPLICATION_JSON).content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").isMap());
    }

    @Test
    void returnsConflictForDuplicateFacultyIdentity() throws Exception {
        when(facultyService.create(any())).thenThrow(new ConflictException("Faculty email already exists"));

        mockMvc.perform(post("/api/faculty").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Faculty email already exists"));
    }

    private FacultyRequest requestFaculty() {
        return new FacultyRequest(null, "Dr. Taylor Reed", "taylor.reed@example.edu",
                "Computer Science", "Assistant Professor", "North Hall 410", "Active");
    }

    private FacultyResponse faculty() {
        return new FacultyResponse(2003, "FAC-003", "Dr. Taylor Reed", "taylor.reed@example.edu",
                "Computer Science", "Assistant Professor", "North Hall 410", "Active", NOW, NOW);
    }
}
