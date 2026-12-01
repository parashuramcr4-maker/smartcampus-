package com.smartcampus.service;

import com.smartcampus.dto.StudentRequest;
import com.smartcampus.dto.StudentResponse;

import java.util.List;

public interface StudentService {
    List<StudentResponse> findAll();

    StudentResponse findById(long id);

    List<StudentResponse> searchByName(String name);

    StudentResponse create(StudentRequest request);

    StudentResponse update(long id, StudentRequest request);

    void delete(long id);
}
