package com.smartcampus.model;

import java.util.Arrays;
import java.util.Set;

public enum CampusModule {
    STUDENTS("students", Set.of("name", "studentId", "email", "course", "year", "status"), Set.of("studentId", "email")),
    FACULTY("faculty", Set.of("name", "email", "department", "role"), Set.of("email")),
    COURSES("courses", Set.of("code", "name", "department", "instructor", "credits", "enrolled"), Set.of("code")),
    CLASSROOMS("classrooms", Set.of("name", "building", "capacity", "type", "status"), Set.of("name")),
    LABORATORIES("laboratories", Set.of("name", "building", "specialization", "capacity", "supervisor", "status"), Set.of("name")),
    EQUIPMENT("equipment", Set.of("name", "assetId", "category", "location", "quantity", "status"), Set.of("assetId")),
    EVENTS("events", Set.of("name", "date", "time", "location", "category", "attendees"), Set.of("name")),
    BOOKINGS("bookings", Set.of("resource", "date", "time", "requestedBy", "purpose", "status"), Set.of()),
    NOTIFICATIONS("notifications", Set.of("title", "detail", "time", "type", "read"), Set.of());

    private final String apiName;
    private final Set<String> requiredFields;
    private final Set<String> uniqueFields;

    CampusModule(String apiName, Set<String> requiredFields, Set<String> uniqueFields) {
        this.apiName = apiName;
        this.requiredFields = requiredFields;
        this.uniqueFields = uniqueFields;
    }

    public String apiName() {
        return apiName;
    }

    public Set<String> requiredFields() {
        return requiredFields;
    }

    public Set<String> uniqueFields() {
        return uniqueFields;
    }

    public static CampusModule fromApiName(String apiName) {
        return Arrays.stream(values())
                .filter(module -> module.apiName.equalsIgnoreCase(apiName))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown campus module: " + apiName));
    }
}
