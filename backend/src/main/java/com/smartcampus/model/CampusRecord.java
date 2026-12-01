package com.smartcampus.model;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

// Class and object example: constructor-initialized private state and defensive copies demonstrate encapsulation.
public class CampusRecord {
    private final String id;
    private final CampusModule module;
    private final Map<String, Object> fields;
    private final Instant createdAt;
    private final Instant updatedAt;

    public CampusRecord(String id, CampusModule module, Map<String, Object> fields,
                        Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.module = module;
        this.fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public CampusModule getModule() {
        return module;
    }

    public Map<String, Object> getFields() {
        return fields;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Map<String, Object> toApiResponse() {
        Map<String, Object> response = new LinkedHashMap<>(fields);
        response.put("id", id);
        return response;
    }
}
