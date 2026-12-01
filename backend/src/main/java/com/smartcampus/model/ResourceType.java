package com.smartcampus.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum ResourceType {
    CLASSROOM,
    LABORATORY,
    SEMINAR_HALL,
    EQUIPMENT;

    @JsonCreator
    public static ResourceType fromJson(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().replace(' ', '_').toUpperCase(Locale.ROOT);
        return ResourceType.valueOf(normalized);
    }

    @JsonValue
    public String toJson() {
        return name();
    }

    public String databaseType() {
        return this == SEMINAR_HALL ? "CLASSROOM" : name();
    }

    public String resourceColumn() {
        return switch (this) {
            case CLASSROOM, SEMINAR_HALL -> "classroom_id";
            case LABORATORY -> "laboratory_id";
            case EQUIPMENT -> "equipment_id";
        };
    }
}
