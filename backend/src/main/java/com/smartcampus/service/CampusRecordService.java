package com.smartcampus.service;

import com.smartcampus.model.CampusRecord;

import java.util.List;
import java.util.Map;

// Interface abstraction keeps controllers independent of implementation and defines the module CRUD operations.
public interface CampusRecordService {
    List<CampusRecord> list(String module, String search);

    CampusRecord get(String module, String id);

    CampusRecord create(String module, Map<String, Object> fields);

    CampusRecord update(String module, String id, Map<String, Object> fields);

    CampusRecord registerForEvent(String eventId, String userId);

    void delete(String module, String id);
}
