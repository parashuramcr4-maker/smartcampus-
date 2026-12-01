package com.smartcampus.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum BookingStatus {
    PENDING,
    APPROVED,
    REJECTED,
    CANCELLED,
    COMPLETED;

    @JsonCreator
    public static BookingStatus fromJson(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if ("DECLINED".equals(normalized)) {
            return REJECTED;
        }
        return BookingStatus.valueOf(normalized);
    }

    @JsonValue
    public String toJson() {
        return name();
    }

    public String databaseValue() {
        return this == REJECTED ? "DECLINED" : name();
    }
}
