package com.smartcampus.controller;

import com.smartcampus.service.CampusInsightsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class InsightsController {
    private final CampusInsightsService insightsService;

    public InsightsController(CampusInsightsService insightsService) {
        this.insightsService = insightsService;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return insightsService.dashboard();
    }

    @GetMapping("/reports")
    public Map<String, Object> report(@RequestParam(required = false) String period) {
        return insightsService.report(period);
    }
}
