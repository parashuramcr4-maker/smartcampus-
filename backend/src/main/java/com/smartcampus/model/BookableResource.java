package com.smartcampus.model;

public record BookableResource(
        long id,
        ResourceType resourceType,
        String name,
        String location,
        String status,
        int quantity) {
}
