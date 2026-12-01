package com.smartcampus.repository;

import com.smartcampus.model.Student;

import java.util.List;
import java.util.Optional;

public interface StudentRepository {
    List<Student> findAll();

    List<Student> searchByName(String name);

    Optional<Student> findById(long id);

    boolean existsByStudentId(String studentId, Long exceptId);

    boolean existsByEmail(String email, Long exceptId);

    Student insert(Student student);

    Optional<Student> update(Student student);

    boolean deleteById(long id);
}
