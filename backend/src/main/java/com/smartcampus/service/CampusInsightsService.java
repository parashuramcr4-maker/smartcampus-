package com.smartcampus.service;

import java.util.Map;

public interface CampusInsightsService {
    Map<String, Object> dashboard();

    Map<String, Object> report(String period);
}
