package com.smartcampus.repository;

import com.smartcampus.model.Student;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcStudentRepository implements StudentRepository {
    private static final String SELECT_COLUMNS = """
            SELECT id, student_number, full_name, email, program, year_of_study, status,
                   admission_date, created_at, updated_at
            FROM students
            """;

    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<Student> rowMapper = (resultSet, rowNumber) -> {
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        Timestamp updatedAt = resultSet.getTimestamp("updated_at");
        return new Student(
                resultSet.getLong("id"),
                resultSet.getString("student_number"),
                resultSet.getString("full_name"),
                resultSet.getString("email"),
                resultSet.getString("program"),
                resultSet.getInt("year_of_study"),
                resultSet.getString("status"),
                resultSet.getDate("admission_date").toLocalDate(),
                createdAt.toInstant(),
                updatedAt.toInstant());
    };

    public JdbcStudentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Student> findAll() {
        return jdbcTemplate.query(SELECT_COLUMNS + " ORDER BY id", rowMapper);
    }

    @Override
    public List<Student> searchByName(String name) {
        return jdbcTemplate.query(SELECT_COLUMNS
                        + """
                          WHERE LOCATE(LOWER(?), LOWER(full_name)) > 0
                             OR LOCATE(LOWER(?), LOWER(student_number)) > 0
                             OR LOCATE(LOWER(?), LOWER(email)) > 0
                          ORDER BY full_name, id
                          """,
                rowMapper, name, name, name);
    }

    @Override
    public Optional<Student> findById(long id) {
        List<Student> matches = jdbcTemplate.query(SELECT_COLUMNS + " WHERE id = ?", rowMapper, id);
        return matches.stream().findFirst();
    }

    @Override
    public boolean existsByStudentId(String studentId, Long exceptId) {
        return exists("student_number", studentId, exceptId);
    }

    @Override
    public boolean existsByEmail(String email, Long exceptId) {
        return exists("email", email, exceptId);
    }

    @Override
    public Student insert(Student student) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO students
                    (student_number, full_name, email, program, year_of_study, status, admission_date)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, student.studentId());
            statement.setString(2, student.name());
            statement.setString(3, student.email());
            statement.setString(4, student.course());
            statement.setInt(5, student.yearOfStudy());
            statement.setString(6, student.status());
            statement.setDate(7, Date.valueOf(student.admissionDate()));
            return statement;
        }, keyHolder);
        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("The database did not return a student ID");
        }
        return findById(generatedId.longValue()).orElseThrow(() ->
                new IllegalStateException("The created student could not be read back"));
    }

    @Override
    public Optional<Student> update(Student student) {
        jdbcTemplate.update("""
                UPDATE students
                SET student_number = ?, full_name = ?, email = ?, program = ?,
                    year_of_study = ?, status = ?, admission_date = ?
                WHERE id = ?
                """, student.studentId(), student.name(), student.email(), student.course(),
                student.yearOfStudy(), student.status(), Date.valueOf(student.admissionDate()), student.id());
        return findById(student.id());
    }

    @Override
    public boolean deleteById(long id) {
        return jdbcTemplate.update("DELETE FROM students WHERE id = ?", id) > 0;
    }

    private boolean exists(String column, String value, Long exceptId) {
        String sql = "SELECT COUNT(*) FROM students WHERE " + column + " = ?";
        Integer count;
        if (exceptId == null) {
            count = jdbcTemplate.queryForObject(sql, Integer.class, value);
        } else {
            count = jdbcTemplate.queryForObject(sql + " AND id <> ?", Integer.class, value, exceptId);
        }
        return count != null && count > 0;
    }
}
