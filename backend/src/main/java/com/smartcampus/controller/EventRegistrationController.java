package com.smartcampus.controller;

import com.smartcampus.config.BearerTokenFilter;
import com.smartcampus.model.CampusRecord;
import com.smartcampus.service.CampusRecordService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/events")
public class EventRegistrationController {
    private final CampusRecordService recordService;

    public EventRegistrationController(CampusRecordService recordService) {
        this.recordService = recordService;
    }

    @PostMapping("/{eventId}/register")
    public Map<String, Object> register(@PathVariable String eventId, HttpServletRequest request) {
        String userId = (String) request.getAttribute(BearerTokenFilter.AUTHENTICATED_USER_ID);
        CampusRecord event = recordService.registerForEvent(eventId, userId);
        return event.toApiResponse();
    }
}
