package com.smartcampus.repository;

import com.smartcampus.model.CampusModule;
import com.smartcampus.model.CampusRecord;

import java.util.List;
import java.util.Map;
import java.util.Optional;

// Repository interface abstracts storage; JdbcCampusRecordRepository supplies the JDBC CRUD implementation.
public interface CampusRecordRepository {
    List<CampusRecord> findAll(CampusModule module, String search);

    Optional<CampusRecord> findById(CampusModule module, String id);

    CampusRecord insert(CampusModule module, Map<String, Object> fields);

    Optional<CampusRecord> update(CampusModule module, String id, Map<String, Object> fields);

    boolean delete(CampusModule module, String id);

    void lockBookingWrites();

    void insertEventRegistration(String eventId, String userId);

    boolean incrementEventAttendees(String eventId);

    Map<String, Long> countByModule();
}
