package com.smartcampus.service;

import com.smartcampus.repository.CampusRecordRepository;
import org.springframework.stereotype.Service;

@Service
public class DefaultCampusRecordService extends AbstractCampusRecordService {
    public DefaultCampusRecordService(CampusRecordRepository repository, CampusRecordValidator validator) {
        super(repository, validator);
    }
}
