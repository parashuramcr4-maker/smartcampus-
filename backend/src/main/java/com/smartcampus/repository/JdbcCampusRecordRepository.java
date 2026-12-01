package com.smartcampus.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.model.CampusModule;
import com.smartcampus.model.CampusRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

// JDBC, typed collections, generics, and RowMapper's functional-interface lambda are used in this implementation.
@Repository
public class JdbcCampusRecordRepository implements CampusRecordRepository {
    private static final TypeReference<Map<String, Object>> FIELDS_TYPE = new TypeReference<>() { };
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    private final RowMapper<CampusRecord> rowMapper = this::mapRow;

    public JdbcCampusRecordRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<CampusRecord> findAll(CampusModule module, String search) {
        if (search == null || search.isBlank()) {
            return jdbcTemplate.query("""
                    SELECT id, module, data, created_at, updated_at
                    FROM campus_records WHERE module = ? ORDER BY created_at DESC, id
                    """, rowMapper, module.apiName());
        }
        return jdbcTemplate.query("""
                SELECT id, module, data, created_at, updated_at
                FROM campus_records
                WHERE module = ? AND LOWER(CAST(data AS CHAR)) LIKE ?
                ORDER BY created_at DESC, id
                """, rowMapper, module.apiName(), "%" + escapeLike(search.trim().toLowerCase()) + "%");
    }

    @Override
    public Optional<CampusRecord> findById(CampusModule module, String id) {
        List<CampusRecord> records = jdbcTemplate.query("""
                SELECT id, module, data, created_at, updated_at
                FROM campus_records WHERE module = ? AND id = ?
                """, rowMapper, module.apiName(), id);
        return records.stream().findFirst();
    }

    @Override
    public CampusRecord insert(CampusModule module, Map<String, Object> fields) {
        Map<String, Object> storedFields = new LinkedHashMap<>(fields);
        String resourceId = insertBookableResource(module, storedFields);
        if (resourceId != null) {
            storedFields.put("resourceId", resourceId);
        }
        String id = UUID.randomUUID().toString();
        jdbcTemplate.update("""
                INSERT INTO campus_records (id, module, data, created_at, updated_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6))
                """, id, module.apiName(), writeJson(storedFields));
        return findById(module, id).orElseThrow(() ->
                new IllegalStateException("Inserted campus record could not be read back"));
    }

    @Override
    public Optional<CampusRecord> update(CampusModule module, String id, Map<String, Object> fields) {
        Optional<CampusRecord> current = findById(module, id);
        if (current.isEmpty()) {
            return Optional.empty();
        }
        Map<String, Object> storedFields = new LinkedHashMap<>(fields);
        String resourceId = resourceId(module, id, current.get().getFields());
        if (resourceId != null) {
            updateBookableResource(module, resourceId, storedFields);
            storedFields.put("resourceId", resourceId);
        }
        int updated = jdbcTemplate.update("""
                UPDATE campus_records SET data = ?, updated_at = CURRENT_TIMESTAMP(6)
                WHERE module = ? AND id = ?
                """, writeJson(storedFields), module.apiName(), id);
        return updated == 0 ? Optional.empty() : findById(module, id);
    }

    @Override
    public boolean delete(CampusModule module, String id) {
        Optional<CampusRecord> current = findById(module, id);
        if (current.isPresent()) {
            String resourceId = resourceId(module, id, current.get().getFields());
            if (resourceId != null) {
                deleteBookableResource(module, resourceId);
            }
        }
        return jdbcTemplate.update("DELETE FROM campus_records WHERE module = ? AND id = ?",
                module.apiName(), id) > 0;
    }

    @Override
    public void lockBookingWrites() {
        jdbcTemplate.queryForObject("SELECT id FROM campus_booking_guard WHERE id = 1 FOR UPDATE",
                Integer.class);
    }

    @Override
    public void insertEventRegistration(String eventId, String userId) {
        jdbcTemplate.update("""
                INSERT INTO campus_event_registrations (id, event_id, user_id, created_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP(6))
                """, UUID.randomUUID().toString(), eventId, userId);
    }

    @Override
    public boolean incrementEventAttendees(String eventId) {
        return jdbcTemplate.update("""
                UPDATE campus_records
                SET data = JSON_SET(data, '$.attendees',
                    COALESCE(CAST(JSON_UNQUOTE(JSON_EXTRACT(data, '$.attendees')) AS UNSIGNED), 0) + 1),
                    updated_at = CURRENT_TIMESTAMP(6)
                WHERE id = ? AND module = 'events'
                """, eventId) > 0;
    }

    @Override
    public Map<String, Long> countByModule() {
        Map<String, Long> counts = new LinkedHashMap<>();
        jdbcTemplate.query("SELECT module, COUNT(*) AS record_count FROM campus_records GROUP BY module",
                (RowCallbackHandler) resultSet ->
                        counts.put(resultSet.getString("module"), resultSet.getLong("record_count")));
        return counts;
    }

    private CampusRecord mapRow(java.sql.ResultSet resultSet, int rowNumber) throws SQLException {
        try {
            Map<String, Object> fields = objectMapper.readValue(resultSet.getString("data"), FIELDS_TYPE);
            Timestamp createdAt = resultSet.getTimestamp("created_at");
            Timestamp updatedAt = resultSet.getTimestamp("updated_at");
            return new CampusRecord(resultSet.getString("id"),
                    CampusModule.fromApiName(resultSet.getString("module")), fields,
                    createdAt.toInstant(), updatedAt.toInstant());
        } catch (JsonProcessingException exception) {
            throw new SQLException("Stored campus record contains invalid JSON", exception);
        }
    }

    private String writeJson(Map<String, Object> fields) {
        try {
            return objectMapper.writeValueAsString(fields);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Record contains values that cannot be serialized as JSON", exception);
        }
    }

    private String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private String insertBookableResource(CampusModule module, Map<String, Object> fields) {
        String sql;
        Object[] values;
        switch (module) {
            case CLASSROOMS -> {
                sql = """
                        INSERT INTO classrooms (room_code, building, capacity, room_type, equipment_notes, status)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """;
                values = new Object[]{text(fields, "name", 40), text(fields, "building", 120),
                        number(fields, "capacity"), roomType(text(fields, "type")),
                        optionalText(fields, "equipment", 500), resourceStatus(text(fields, "status"))};
            }
            case LABORATORIES -> {
                sql = """
                        INSERT INTO laboratories
                        (lab_code, name, building, specialization, capacity, supervisor_id, status)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """;
                String labCode = "LAB-" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
                values = new Object[]{labCode, text(fields, "name", 140), text(fields, "building", 120),
                        text(fields, "specialization", 160), number(fields, "capacity"),
                        facultyId(text(fields, "supervisor")), resourceStatus(text(fields, "status"))};
            }
            case EQUIPMENT -> {
                sql = """
                        INSERT INTO equipment (asset_tag, name, category, quantity, location, status)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """;
                values = new Object[]{text(fields, "assetId", 40), text(fields, "name", 140),
                        text(fields, "category", 80), number(fields, "quantity"),
                        text(fields, "location", 160), equipmentStatus(text(fields, "status"))};
            }
            default -> {
                return null;
            }
        }
        return insertGeneratedId(sql, values);
    }

    private void updateBookableResource(CampusModule module, String resourceId, Map<String, Object> fields) {
        long id = Long.parseLong(resourceId);
        switch (module) {
            case CLASSROOMS -> jdbcTemplate.update("""
                    UPDATE classrooms
                    SET room_code = ?, building = ?, capacity = ?, room_type = ?,
                        equipment_notes = ?, status = ?
                    WHERE id = ?
                    """, text(fields, "name", 40), text(fields, "building", 120), number(fields, "capacity"),
                    roomType(text(fields, "type")), optionalText(fields, "equipment", 500),
                    resourceStatus(text(fields, "status")), id);
            case LABORATORIES -> jdbcTemplate.update("""
                    UPDATE laboratories
                    SET name = ?, building = ?, specialization = ?, capacity = ?,
                        supervisor_id = ?, status = ?
                    WHERE id = ?
                    """, text(fields, "name", 140), text(fields, "building", 120), text(fields, "specialization", 160),
                    number(fields, "capacity"), facultyId(text(fields, "supervisor")),
                    resourceStatus(text(fields, "status")), id);
            case EQUIPMENT -> jdbcTemplate.update("""
                    UPDATE equipment
                    SET asset_tag = ?, name = ?, category = ?, quantity = ?, location = ?, status = ?
                    WHERE id = ?
                    """, text(fields, "assetId", 40), text(fields, "name", 140), text(fields, "category", 80),
                    number(fields, "quantity"), text(fields, "location", 160),
                    equipmentStatus(text(fields, "status")), id);
            default -> {
            }
        }
    }

    private void deleteBookableResource(CampusModule module, String resourceId) {
        long id = Long.parseLong(resourceId);
        String table = switch (module) {
            case CLASSROOMS -> "classrooms";
            case LABORATORIES -> "laboratories";
            case EQUIPMENT -> "equipment";
            default -> null;
        };
        if (table != null) {
            jdbcTemplate.update("DELETE FROM " + table + " WHERE id = ?", id);
        }
    }

    private String insertGeneratedId(String sql, Object[] values) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int index = 0; index < values.length; index++) {
                statement.setObject(index + 1, values[index]);
            }
            return statement;
        }, keyHolder);
        Number id = keyHolder.getKey();
        if (id == null) {
            throw new IllegalStateException("The database did not return a resource ID");
        }
        return id.toString();
    }

    private String resourceId(CampusModule module, String id, Map<String, Object> fields) {
        if (module != CampusModule.CLASSROOMS
                && module != CampusModule.LABORATORIES
                && module != CampusModule.EQUIPMENT) {
            return null;
        }
        Object value = fields.get("resourceId");
        if (value != null) {
            return value.toString();
        }
        return id.matches("\\d+") ? id : null;
    }

    private Long facultyId(String name) {
        List<Long> matches = jdbcTemplate.query(
                "SELECT id FROM faculty WHERE LOWER(full_name) = LOWER(?)",
                (resultSet, rowNumber) -> resultSet.getLong("id"), name);
        return matches.stream().findFirst().orElse(null);
    }

    private String roomType(String value) {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "lecture hall" -> "LECTURE_HALL";
            case "seminar room", "seminar hall" -> "SEMINAR_ROOM";
            case "auditorium" -> "AUDITORIUM";
            default -> "CLASSROOM";
        };
    }

    private String resourceStatus(String value) {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "in use" -> "IN_USE";
            case "maintenance" -> "MAINTENANCE";
            case "inactive" -> "INACTIVE";
            default -> "AVAILABLE";
        };
    }

    private String equipmentStatus(String value) {
        return "retired".equalsIgnoreCase(value.trim()) ? "RETIRED" : resourceStatus(value);
    }

    private String text(Map<String, Object> fields, String key) {
        Object value = fields.get(key);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException(key + " is required for a bookable resource");
        }
        return value.toString().trim();
    }

    private String text(Map<String, Object> fields, String key, int maxLength) {
        String result = text(fields, key);
        if (result.length() > maxLength) {
            throw new IllegalArgumentException(key + " must be " + maxLength + " characters or fewer");
        }
        return result;
    }

    private String optionalText(Map<String, Object> fields, String key, int maxLength) {
        Object value = fields.get(key);
        if (value == null || value.toString().isBlank()) {
            return null;
        }
        String result = value.toString().trim();
        if (result.length() > maxLength) {
            throw new IllegalArgumentException(key + " must be " + maxLength + " characters or fewer");
        }
        return result;
    }

    private int number(Map<String, Object> fields, String key) {
        Object value = fields.get(key);
        int parsed;
        try {
            parsed = new java.math.BigDecimal(value.toString()).intValueExact();
        } catch (NumberFormatException | ArithmeticException | NullPointerException exception) {
            throw new IllegalArgumentException(key + " must be a whole number", exception);
        }
        if (key.equals("capacity") && parsed > 65_535) {
            throw new IllegalArgumentException("capacity must be 65535 or less");
        }
        if (key.equals("quantity") && parsed < 0) {
            throw new IllegalArgumentException("quantity must be zero or more");
        }
        return parsed;
    }
}
