package com.smartcampus.model;

// Encapsulation keeps user credentials and identity behind constructor-initialized fields and accessors.
public class CampusUser {
    private final String id;
    private final String email;
    private final String fullName;
    private final String passwordHash;
    private final String status;

    public CampusUser(String id, String email, String fullName, String passwordHash, String status) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getStatus() {
        return status;
    }
}
