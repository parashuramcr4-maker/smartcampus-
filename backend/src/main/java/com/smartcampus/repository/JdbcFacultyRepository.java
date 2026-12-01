package com.smartcampus.repository;

import com.smartcampus.model.Faculty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcFacultyRepository implements FacultyRepository {
    private static final String SELECT_COLUMNS = """
            SELECT id, employee_number, full_name, email, department, title, office, status,
                   created_at, updated_at
            FROM faculty
            """;

    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<Faculty> rowMapper = (resultSet, rowNumber) -> {
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        Timestamp updatedAt = resultSet.getTimestamp("updated_at");
        return new Faculty(
                resultSet.getLong("id"),
                resultSet.getString("employee_number"),
                resultSet.getString("full_name"),
                resultSet.getString("email"),
                resultSet.getString("department"),
                resultSet.getString("title"),
                resultSet.getString("office"),
                resultSet.getString("status"),
                createdAt.toInstant(),
                updatedAt.toInstant());
    };

    public JdbcFacultyRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Faculty> findAll() {
        return jdbcTemplate.query(SELECT_COLUMNS + " ORDER BY id", rowMapper);
    }

    @Override
    public Optional<Faculty> findById(long id) {
        List<Faculty> matches = jdbcTemplate.query(SELECT_COLUMNS + " WHERE id = ?", rowMapper, id);
        return matches.stream().findFirst();
    }

    @Override
    public boolean existsByEmployeeNumber(String employeeNumber, Long exceptId) {
        return exists("employee_number", employeeNumber, exceptId);
    }

    @Override
    public boolean existsByEmail(String email, Long exceptId) {
        return exists("email", email, exceptId);
    }

    @Override
    public Faculty insert(Faculty faculty) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO faculty
                    (employee_number, full_name, email, department, title, office, status)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, faculty.employeeNumber());
            statement.setString(2, faculty.name());
            statement.setString(3, faculty.email());
            statement.setString(4, faculty.department());
            statement.setString(5, faculty.role());
            statement.setString(6, faculty.office());
            statement.setString(7, faculty.status());
            return statement;
        }, keyHolder);
        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("The database did not return a faculty ID");
        }
        return findById(generatedId.longValue()).orElseThrow(() ->
                new IllegalStateException("The created faculty member could not be read back"));
    }

    @Override
    public Optional<Faculty> update(Faculty faculty) {
        jdbcTemplate.update("""
                UPDATE faculty
                SET employee_number = ?, full_name = ?, email = ?, department = ?,
                    title = ?, office = ?, status = ?
                WHERE id = ?
                """, faculty.employeeNumber(), faculty.name(), faculty.email(), faculty.department(),
                faculty.role(), faculty.office(), faculty.status(), faculty.id());
        return findById(faculty.id());
    }

    @Override
    public boolean deleteById(long id) {
        return jdbcTemplate.update("DELETE FROM faculty WHERE id = ?", id) > 0;
    }

    private boolean exists(String column, String value, Long exceptId) {
        String sql = "SELECT COUNT(*) FROM faculty WHERE " + column + " = ?";
        Integer count;
        if (exceptId == null) {
            count = jdbcTemplate.queryForObject(sql, Integer.class, value);
        } else {
            count = jdbcTemplate.queryForObject(sql + " AND id <> ?", Integer.class, value, exceptId);
        }
        return count != null && count > 0;
    }
}
