package com.smartcampus.repository;

import com.smartcampus.exception.ResourceNotFoundException;
import com.smartcampus.model.BookingStatus;
import com.smartcampus.model.BookableResource;
import com.smartcampus.model.ResourceBooking;
import com.smartcampus.model.ResourceType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcResourceBookingRepository implements ResourceBookingRepository {
    private static final String SELECT_BOOKING = """
            SELECT b.id, b.user_id,
                   COALESCE(b.classroom_id, b.laboratory_id, b.equipment_id) AS resource_id,
                   CASE
                     WHEN b.resource_type = 'CLASSROOM'
                          AND c.room_type IN ('SEMINAR_ROOM', 'AUDITORIUM') THEN 'SEMINAR_HALL'
                     ELSE b.resource_type
                   END AS api_resource_type,
                   COALESCE(c.room_code, l.lab_code, e.asset_tag) AS resource_name,
                   b.starts_at, b.ends_at, b.purpose,
                   CASE WHEN b.status = 'DECLINED' THEN 'REJECTED' ELSE b.status END AS api_status,
                   b.reviewed_by, b.reviewed_at, b.created_at, b.updated_at
            FROM resource_bookings b
            LEFT JOIN classrooms c ON c.id = b.classroom_id
            LEFT JOIN laboratories l ON l.id = b.laboratory_id
            LEFT JOIN equipment e ON e.id = b.equipment_id
            """;

    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<ResourceBooking> bookingMapper = this::mapBooking;

    public JdbcResourceBookingRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void lockBookingWrites() {
        // The InnoDB guard row serializes booking writes across application threads and server instances.
        jdbcTemplate.queryForObject(
                "SELECT id FROM campus_booking_guard WHERE id = 1 FOR UPDATE", Integer.class);
    }

    @Override
    public List<BookableResource> findResources() {
        return jdbcTemplate.query("""
                SELECT id, CASE
                             WHEN room_type IN ('SEMINAR_ROOM', 'AUDITORIUM') THEN 'SEMINAR_HALL'
                             ELSE 'CLASSROOM'
                           END AS resource_type,
                       room_code AS resource_name, building AS resource_location,
                       status, 1 AS quantity
                FROM classrooms
                UNION ALL
                SELECT id, 'LABORATORY' AS resource_type, name AS resource_name,
                       building AS resource_location, status, 1 AS quantity
                FROM laboratories
                UNION ALL
                SELECT id, 'EQUIPMENT' AS resource_type, name AS resource_name,
                       location AS resource_location, status, quantity
                FROM equipment
                ORDER BY resource_type, resource_name
                """, (resultSet, rowNumber) -> new BookableResource(
                resultSet.getLong("id"),
                ResourceType.valueOf(resultSet.getString("resource_type")),
                resultSet.getString("resource_name"),
                resultSet.getString("resource_location"),
                resultSet.getString("status"),
                resultSet.getInt("quantity")));
    }

    @Override
    public Optional<ResourceInfo> lockResource(ResourceType resourceType, long resourceId) {
        String sql = switch (resourceType) {
            case CLASSROOM, SEMINAR_HALL -> """
                    SELECT id, room_code AS resource_name, status, 'CLASSROOM' AS resource_category,
                           room_type AS resource_subtype
                    FROM classrooms WHERE id = ? FOR UPDATE
                    """;
            case LABORATORY -> """
                    SELECT id, lab_code AS resource_name, status, 'LABORATORY' AS resource_category,
                           'LABORATORY' AS resource_subtype
                    FROM laboratories WHERE id = ? FOR UPDATE
                    """;
            case EQUIPMENT -> """
                    SELECT id, asset_tag AS resource_name, status, 'EQUIPMENT' AS resource_category,
                           'EQUIPMENT' AS resource_subtype
                    FROM equipment WHERE id = ? FOR UPDATE
                    """;
        };
        List<ResourceInfo> resources = jdbcTemplate.query(sql, (resultSet, row) ->
                new ResourceInfo(resultSet.getLong("id"), resultSet.getString("resource_name"),
                        resultSet.getString("status"), resultSet.getString("resource_category"),
                        resultSet.getString("resource_subtype")), resourceId);
        return resources.stream().findFirst();
    }

    @Override
    public boolean hasOverlappingBooking(ResourceType resourceType, long resourceId,
                                         LocalDateTime start, LocalDateTime end, Long excludedBookingId) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*) FROM resource_bookings
                WHERE resource_type = ? AND
                """).append(resourceType.resourceColumn()).append("""
                 = ? AND status IN ('PENDING', 'APPROVED')
                  AND starts_at < ? AND ends_at > ?
                """);
        List<Object> parameters = new ArrayList<>();
        parameters.add(resourceType.databaseType());
        parameters.add(resourceId);
        parameters.add(Timestamp.valueOf(end));
        parameters.add(Timestamp.valueOf(start));
        if (excludedBookingId != null) {
            sql.append(" AND id <> ?");
            parameters.add(excludedBookingId);
        }
        Integer count = jdbcTemplate.queryForObject(sql.toString(), Integer.class, parameters.toArray());
        return count != null && count > 0;
    }

    @Override
    public List<ResourceBooking> findAll(ResourceType resourceType, Long resourceId, LocalDate bookingDate,
                                          BookingStatus status, String userId) {
        StringBuilder sql = new StringBuilder(SELECT_BOOKING).append(" WHERE 1 = 1");
        List<Object> parameters = new ArrayList<>();
        if (resourceType != null) {
            appendResourceTypeFilter(sql, parameters, resourceType);
        }
        if (resourceId != null) {
            if (resourceType == null) {
                sql.append(" AND (b.classroom_id = ? OR b.laboratory_id = ? OR b.equipment_id = ?)");
                parameters.add(resourceId);
                parameters.add(resourceId);
                parameters.add(resourceId);
            } else {
                sql.append(" AND b.").append(resourceType.resourceColumn()).append(" = ?");
                parameters.add(resourceId);
            }
        }
        if (bookingDate != null) {
            sql.append(" AND DATE(b.starts_at) = ?");
            parameters.add(bookingDate);
        }
        if (status != null) {
            sql.append(" AND b.status = ?");
            parameters.add(status.databaseValue());
        }
        if (userId != null && !userId.isBlank()) {
            sql.append(" AND b.user_id = ?");
            parameters.add(userId);
        }
        sql.append(" ORDER BY b.starts_at, b.id");
        return jdbcTemplate.query(sql.toString(), bookingMapper, parameters.toArray());
    }

    @Override
    public Optional<ResourceBooking> findById(long id) {
        List<ResourceBooking> bookings = jdbcTemplate.query(
                SELECT_BOOKING + " WHERE b.id = ?", bookingMapper, id);
        return bookings.stream().findFirst();
    }

    @Override
    public ResourceBooking insert(String userId, ResourceType resourceType, long resourceId,
                                  LocalDateTime start, LocalDateTime end, String purpose) {
        String sql = """
                INSERT INTO resource_bookings
                    (user_id, resource_type, classroom_id, laboratory_id, equipment_id,
                     starts_at, ends_at, purpose, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        PreparedStatementCreator statementCreator = connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, userId);
            statement.setString(2, resourceType.databaseType());
            statement.setObject(3, resourceType == ResourceType.CLASSROOM
                    || resourceType == ResourceType.SEMINAR_HALL ? resourceId : null);
            statement.setObject(4, resourceType == ResourceType.LABORATORY ? resourceId : null);
            statement.setObject(5, resourceType == ResourceType.EQUIPMENT ? resourceId : null);
            statement.setTimestamp(6, Timestamp.valueOf(start));
            statement.setTimestamp(7, Timestamp.valueOf(end));
            statement.setString(8, purpose);
            return statement;
        };
        jdbcTemplate.update(statementCreator, keyHolder);
        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("Created booking did not return an ID");
        }
        return findById(generatedId.longValue()).orElseThrow(() ->
                new IllegalStateException("Created booking could not be read back"));
    }

    @Override
    public Optional<ResourceBooking> update(long id, ResourceType resourceType, long resourceId,
                                            LocalDateTime start, LocalDateTime end, String purpose) {
        int updated = jdbcTemplate.update("""
                UPDATE resource_bookings
                SET resource_type = ?, classroom_id = ?, laboratory_id = ?, equipment_id = ?,
                    starts_at = ?, ends_at = ?, purpose = ?
                WHERE id = ? AND status = 'PENDING'
                """,
                resourceType.databaseType(),
                resourceType == ResourceType.CLASSROOM || resourceType == ResourceType.SEMINAR_HALL
                        ? resourceId : null,
                resourceType == ResourceType.LABORATORY ? resourceId : null,
                resourceType == ResourceType.EQUIPMENT ? resourceId : null,
                Timestamp.valueOf(start), Timestamp.valueOf(end), purpose, id);
        return updated == 0 ? Optional.empty() : findById(id);
    }

    @Override
    public boolean changeStatus(long id, BookingStatus status, String reviewedBy) {
        return jdbcTemplate.update("""
                UPDATE resource_bookings
                SET status = ?, reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status = 'PENDING'
                """, status.databaseValue(), reviewedBy, id) > 0;
    }

    @Override
    public boolean cancel(long id) {
        return jdbcTemplate.update("""
                UPDATE resource_bookings SET status = 'CANCELLED'
                WHERE id = ? AND status IN ('PENDING', 'APPROVED')
                """, id) > 0;
    }

    @Override
    public boolean deletePending(long id) {
        return jdbcTemplate.update(
                "DELETE FROM resource_bookings WHERE id = ? AND status = 'PENDING'", id) > 0;
    }

    private void appendResourceTypeFilter(StringBuilder sql, List<Object> parameters,
                                          ResourceType resourceType) {
        if (resourceType == ResourceType.SEMINAR_HALL) {
            sql.append("""
                     AND b.resource_type = 'CLASSROOM'
                     AND c.room_type IN ('SEMINAR_ROOM', 'AUDITORIUM')
                    """);
        } else if (resourceType == ResourceType.CLASSROOM) {
            sql.append("""
                     AND b.resource_type = 'CLASSROOM'
                     AND c.room_type NOT IN ('SEMINAR_ROOM', 'AUDITORIUM')
                    """);
        } else {
            sql.append(" AND b.resource_type = ?");
            parameters.add(resourceType.databaseType());
        }
    }

    private ResourceBooking mapBooking(java.sql.ResultSet resultSet, int rowNumber) throws SQLException {
        LocalDateTime start = resultSet.getTimestamp("starts_at").toLocalDateTime();
        LocalDateTime end = resultSet.getTimestamp("ends_at").toLocalDateTime();
        Timestamp reviewedAt = resultSet.getTimestamp("reviewed_at");
        return new ResourceBooking(
                resultSet.getLong("id"),
                resultSet.getString("user_id"),
                resultSet.getLong("resource_id"),
                ResourceType.valueOf(resultSet.getString("api_resource_type")),
                resultSet.getString("resource_name"),
                start.toLocalDate(),
                start.toLocalTime(),
                end.toLocalTime(),
                resultSet.getString("purpose"),
                BookingStatus.valueOf(resultSet.getString("api_status")),
                resultSet.getString("reviewed_by"),
                reviewedAt == null ? null : reviewedAt.toInstant(),
                resultSet.getTimestamp("created_at").toInstant(),
                resultSet.getTimestamp("updated_at").toInstant());
    }
}
