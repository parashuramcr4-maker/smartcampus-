package com.smartcampus.controller;

import com.smartcampus.config.BearerTokenFilter;
import com.smartcampus.dto.ResourceBookingRequest;
import com.smartcampus.exception.ConflictException;
import com.smartcampus.model.BookingAvailability;
import com.smartcampus.model.BookingStatus;
import com.smartcampus.model.BookableResource;
import com.smartcampus.model.ResourceBooking;
import com.smartcampus.model.ResourceType;
import com.smartcampus.repository.AuthRepository;
import com.smartcampus.service.ResourceBookingService;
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

@WebMvcTest(ResourceBookingController.class)
@AutoConfigureMockMvc(addFilters = false)
class ResourceBookingControllerTest {
    private static final String USER_ID = "00000000-0000-4000-8000-000000000001";
    private static final String VALID_REQUEST = """
            {"resourceId":4001,"resourceType":"CLASSROOM","bookingDate":"2030-06-15",
             "startTime":"10:00","endTime":"11:00","purpose":"Project presentation"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ResourceBookingService bookingService;

    @MockitoBean
    private AuthRepository authRepository;

    @MockitoBean
    private AccessTokenService accessTokenService;

    @Test
    void listsBookableResourcesFromNormalizedTables() throws Exception {
        when(bookingService.findResources()).thenReturn(List.of(
                new BookableResource(4001, ResourceType.SEMINAR_HALL, "NH-204",
                        "North Hall", "AVAILABLE", 1)));

        mockMvc.perform(get("/api/bookings/resources"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(4001))
                .andExpect(jsonPath("$[0].resourceType").value("SEMINAR_HALL"));
    }

    @Test
    void listsAndFiltersBookings() throws Exception {
        when(bookingService.findAll(ResourceType.CLASSROOM, 4001L,
                LocalDate.of(2030, 6, 15), BookingStatus.PENDING, null))
                .thenReturn(List.of(booking(BookingStatus.PENDING)));

        mockMvc.perform(get("/api/bookings")
                        .param("resourceType", "CLASSROOM")
                        .param("resourceId", "4001")
                        .param("bookingDate", "2030-06-15")
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].resourceId").value(4001))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    void getsBookingById() throws Exception {
        when(bookingService.findById(9001)).thenReturn(booking(BookingStatus.PENDING));

        mockMvc.perform(get("/api/bookings/9001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(9001))
                .andExpect(jsonPath("$.userId").value(USER_ID));
    }

    @Test
    void createsBookingForAuthenticatedUser() throws Exception {
        when(bookingService.create(USER_ID, request())).thenReturn(booking(BookingStatus.PENDING));

        mockMvc.perform(post("/api/bookings")
                        .requestAttr(BearerTokenFilter.AUTHENTICATED_USER_ID, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/bookings/9001")))
                .andExpect(jsonPath("$.userId").value(USER_ID))
                .andExpect(jsonPath("$.bookingDate").value("2030-06-15"));
    }

    @Test
    void updatesBooking() throws Exception {
        when(bookingService.update(9001, USER_ID, request())).thenReturn(booking(BookingStatus.PENDING));

        mockMvc.perform(put("/api/bookings/9001")
                        .requestAttr(BearerTokenFilter.AUTHENTICATED_USER_ID, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purpose").value("Project presentation"));
    }

    @Test
    void cancelsBooking() throws Exception {
        when(bookingService.cancel(9001, USER_ID)).thenReturn(booking(BookingStatus.CANCELLED));

        mockMvc.perform(post("/api/bookings/9001/cancel")
                        .requestAttr(BearerTokenFilter.AUTHENTICATED_USER_ID, USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void approvesBooking() throws Exception {
        when(bookingService.approve(9001, USER_ID)).thenReturn(booking(BookingStatus.APPROVED));

        mockMvc.perform(post("/api/bookings/9001/approve")
                        .requestAttr(BearerTokenFilter.AUTHENTICATED_USER_ID, USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void rejectsBooking() throws Exception {
        when(bookingService.reject(9001, USER_ID)).thenReturn(booking(BookingStatus.REJECTED));

        mockMvc.perform(post("/api/bookings/9001/reject")
                        .requestAttr(BearerTokenFilter.AUTHENTICATED_USER_ID, USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }

    @Test
    void deletesPendingBooking() throws Exception {
        mockMvc.perform(delete("/api/bookings/9001")
                        .requestAttr(BearerTokenFilter.AUTHENTICATED_USER_ID, USER_ID))
                .andExpect(status().isNoContent());
        verify(bookingService).delete(9001, USER_ID);
    }

    @Test
    void checksAvailability() throws Exception {
        when(bookingService.checkAvailability(ResourceType.SEMINAR_HALL, 4001,
                LocalDate.of(2030, 6, 15), LocalTime.of(10, 0), LocalTime.of(11, 0), null))
                .thenReturn(new BookingAvailability(4001, ResourceType.SEMINAR_HALL,
                        LocalDate.of(2030, 6, 15), LocalTime.of(10, 0), LocalTime.of(11, 0),
                        false, "Resource has an overlapping pending or approved booking"));

        mockMvc.perform(get("/api/bookings/availability")
                        .param("resourceType", "SEMINAR_HALL")
                        .param("resourceId", "4001")
                        .param("bookingDate", "2030-06-15")
                        .param("startTime", "10:00")
                        .param("endTime", "11:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.message").value(
                        "Resource has an overlapping pending or approved booking"));
    }

    @Test
    void rejectsInvalidBookingInput() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .requestAttr(BearerTokenFilter.AUTHENTICATED_USER_ID, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"resourceId":0,"resourceType":"UNKNOWN","bookingDate":"invalid",
                                 "startTime":"later","endTime":"earlier","purpose":""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsConflictWhenBookingOverlaps() throws Exception {
        when(bookingService.create(USER_ID, request()))
                .thenThrow(new ConflictException("This resource already has an overlapping booking"));

        mockMvc.perform(post("/api/bookings")
                        .requestAttr(BearerTokenFilter.AUTHENTICATED_USER_ID, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "This resource already has an overlapping booking"));
    }

    private ResourceBookingRequest request() {
        return new ResourceBookingRequest(4001L, ResourceType.CLASSROOM, LocalDate.of(2030, 6, 15),
                LocalTime.of(10, 0), LocalTime.of(11, 0), "Project presentation");
    }

    private ResourceBooking booking(BookingStatus status) {
        return new ResourceBooking(9001, USER_ID, 4001, ResourceType.CLASSROOM, "SCI-204",
                LocalDate.of(2030, 6, 15), LocalTime.of(10, 0), LocalTime.of(11, 0),
                "Project presentation", status, null, null,
                Instant.parse("2030-01-01T10:00:00Z"), Instant.parse("2030-01-01T10:00:00Z"));
    }
}
