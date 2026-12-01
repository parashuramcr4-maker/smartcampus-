package com.smartcampus.controller;

import com.smartcampus.model.CampusModule;
import com.smartcampus.model.CampusRecord;
import com.smartcampus.model.ResourceBooking;
import com.smartcampus.model.BookingStatus;
import com.smartcampus.model.ResourceType;
import com.smartcampus.repository.AuthRepository;
import com.smartcampus.service.CampusRecordService;
import com.smartcampus.service.ResourceBookingService;
import com.smartcampus.service.StudentService;
import com.smartcampus.util.AccessTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        CampusRecordController.class, StudentController.class, ResourceBookingController.class
})
@AutoConfigureMockMvc(addFilters = false)
class CampusRouteMappingTest {
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CampusRecordService campusRecordService;

    @MockitoBean
    private ResourceBookingService resourceBookingService;

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private AuthRepository authRepository;

    @MockitoBean
    private AccessTokenService accessTokenService;

    @Test
    void studentRouteUsesRelationalStudentController() throws Exception {
        when(studentService.findAll()).thenReturn(List.of(new com.smartcampus.dto.StudentResponse(
                1001, "STU-001", "Jane Doe", "jane@example.edu", "Computer Science",
                "1st Year", "Active", null, NOW, NOW)));

        mockMvc.perform(get("/api/students").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value("STU-001"));
    }

    @Test
    void otherModulesRemainRoutedThroughGenericController() throws Exception {
        CampusRecord course = new CampusRecord("course-1", CampusModule.COURSES,
                Map.of("code", "CS 101", "name", "Foundations of Computing"), NOW, NOW);
        when(campusRecordService.list("courses", null)).thenReturn(List.of(course));

        mockMvc.perform(get("/api/courses").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("CS 101"));
    }

    @Test
    void bookingRouteUsesRelationalBookingController() throws Exception {
        when(resourceBookingService.findAll(null, null, null, null, null))
                .thenReturn(List.of(new ResourceBooking(9001, "user-1", 4001,
                        ResourceType.SEMINAR_HALL, "AUD-1", LocalDate.of(2030, 6, 15),
                        LocalTime.of(10, 0), LocalTime.of(11, 0), "PBL presentation",
                        BookingStatus.PENDING, null, null, NOW, NOW)));

        mockMvc.perform(get("/api/bookings").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].resourceType").value("SEMINAR_HALL"))
                .andExpect(jsonPath("$[0].resourceId").value(4001));
    }
}
