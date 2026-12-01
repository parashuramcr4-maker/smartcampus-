package com.smartcampus.repository;

import com.smartcampus.model.Faculty;

import java.util.List;
import java.util.Optional;

public interface FacultyRepository {
    List<Faculty> findAll();

    Optional<Faculty> findById(long id);

    boolean existsByEmployeeNumber(String employeeNumber, Long exceptId);

    boolean existsByEmail(String email, Long exceptId);

    Faculty insert(Faculty faculty);

    Optional<Faculty> update(Faculty faculty);

    boolean deleteById(long id);
}
