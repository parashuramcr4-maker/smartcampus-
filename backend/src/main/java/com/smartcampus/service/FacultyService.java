package com.smartcampus.service;

import com.smartcampus.dto.FacultyRequest;
import com.smartcampus.dto.FacultyResponse;

import java.util.List;

public interface FacultyService {
    List<FacultyResponse> findAll();

    FacultyResponse findById(long id);

    FacultyResponse create(FacultyRequest request);

    FacultyResponse update(long id, FacultyRequest request);

    void delete(long id);
}
