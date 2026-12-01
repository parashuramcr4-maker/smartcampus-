CREATE DATABASE IF NOT EXISTS smart_campus_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE smart_campus_db;

CREATE TABLE IF NOT EXISTS users (
    id CHAR(36) NOT NULL PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(200) NOT NULL,
    role ENUM('ADMIN', 'FACULTY', 'STUDENT') NOT NULL DEFAULT 'STUDENT',
    status ENUM('ACTIVE', 'SUSPENDED') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_users_email UNIQUE (email),
    INDEX idx_users_role_status (role, status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS students (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id CHAR(36) NULL,
    student_number VARCHAR(32) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    program VARCHAR(120) NOT NULL,
    year_of_study TINYINT UNSIGNED NOT NULL,
    status ENUM('ACTIVE', 'ON_LEAVE', 'GRADUATED') NOT NULL DEFAULT 'ACTIVE',
    admission_date DATE NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_students_number UNIQUE (student_number),
    CONSTRAINT uq_students_email UNIQUE (email),
    CONSTRAINT uq_students_user UNIQUE (user_id),
    CONSTRAINT chk_students_year CHECK (year_of_study BETWEEN 1 AND 8),
    CONSTRAINT fk_students_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_students_program_status (program, status),
    INDEX idx_students_name (full_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS faculty (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id CHAR(36) NULL,
    employee_number VARCHAR(32) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    department VARCHAR(120) NOT NULL,
    title VARCHAR(100) NOT NULL,
    office VARCHAR(100) NULL,
    status ENUM('ACTIVE', 'ON_LEAVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_faculty_employee_number UNIQUE (employee_number),
    CONSTRAINT uq_faculty_email UNIQUE (email),
    CONSTRAINT uq_faculty_user UNIQUE (user_id),
    CONSTRAINT fk_faculty_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_faculty_department_status (department, status),
    INDEX idx_faculty_name (full_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS courses (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    course_code VARCHAR(24) NOT NULL,
    name VARCHAR(160) NOT NULL,
    department VARCHAR(120) NOT NULL,
    instructor_id BIGINT UNSIGNED NULL,
    credits DECIMAL(4, 1) NOT NULL,
    capacity SMALLINT UNSIGNED NOT NULL DEFAULT 100,
    description TEXT NULL,
    status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_courses_code UNIQUE (course_code),
    CONSTRAINT chk_courses_credits CHECK (credits > 0),
    CONSTRAINT chk_courses_capacity CHECK (capacity > 0),
    CONSTRAINT fk_courses_instructor FOREIGN KEY (instructor_id)
        REFERENCES faculty (id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_courses_department (department),
    INDEX idx_courses_name (name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS student_courses (
    student_id BIGINT UNSIGNED NOT NULL,
    course_id BIGINT UNSIGNED NOT NULL,
    semester VARCHAR(32) NOT NULL,
    enrolled_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    grade VARCHAR(4) NULL,
    status ENUM('ENROLLED', 'COMPLETED', 'WITHDRAWN') NOT NULL DEFAULT 'ENROLLED',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (student_id, course_id, semester),
    CONSTRAINT fk_student_courses_student FOREIGN KEY (student_id)
        REFERENCES students (id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_student_courses_course FOREIGN KEY (course_id)
        REFERENCES courses (id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_student_courses_course_status (course_id, status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS classrooms (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    room_code VARCHAR(40) NOT NULL,
    building VARCHAR(120) NOT NULL,
    capacity SMALLINT UNSIGNED NOT NULL,
    room_type ENUM('CLASSROOM', 'LECTURE_HALL', 'SEMINAR_ROOM', 'AUDITORIUM') NOT NULL,
    equipment_notes VARCHAR(500) NULL,
    status ENUM('AVAILABLE', 'IN_USE', 'MAINTENANCE', 'INACTIVE') NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_classrooms_room_code UNIQUE (room_code),
    CONSTRAINT chk_classrooms_capacity CHECK (capacity > 0),
    INDEX idx_classrooms_building_status (building, status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS laboratories (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    lab_code VARCHAR(40) NOT NULL,
    name VARCHAR(140) NOT NULL,
    building VARCHAR(120) NOT NULL,
    classroom_id BIGINT UNSIGNED NULL,
    specialization VARCHAR(160) NOT NULL,
    capacity SMALLINT UNSIGNED NOT NULL,
    supervisor_id BIGINT UNSIGNED NULL,
    status ENUM('AVAILABLE', 'IN_USE', 'MAINTENANCE', 'INACTIVE') NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_laboratories_code UNIQUE (lab_code),
    CONSTRAINT uq_laboratories_classroom UNIQUE (classroom_id),
    CONSTRAINT chk_laboratories_capacity CHECK (capacity > 0),
    CONSTRAINT fk_laboratories_classroom FOREIGN KEY (classroom_id)
        REFERENCES classrooms (id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_laboratories_supervisor FOREIGN KEY (supervisor_id)
        REFERENCES faculty (id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_laboratories_building_status (building, status),
    INDEX idx_laboratories_specialization (specialization)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS equipment (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    asset_tag VARCHAR(40) NOT NULL,
    name VARCHAR(140) NOT NULL,
    category VARCHAR(80) NOT NULL,
    quantity INT UNSIGNED NOT NULL DEFAULT 1,
    location VARCHAR(160) NOT NULL,
    classroom_id BIGINT UNSIGNED NULL,
    laboratory_id BIGINT UNSIGNED NULL,
    status ENUM('AVAILABLE', 'IN_USE', 'MAINTENANCE', 'RETIRED') NOT NULL DEFAULT 'AVAILABLE',
    purchased_on DATE NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_equipment_asset_tag UNIQUE (asset_tag),
    CONSTRAINT chk_equipment_one_location CHECK (classroom_id IS NULL OR laboratory_id IS NULL),
    CONSTRAINT fk_equipment_classroom FOREIGN KEY (classroom_id)
        REFERENCES classrooms (id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_equipment_laboratory FOREIGN KEY (laboratory_id)
        REFERENCES laboratories (id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_equipment_category_status (category, status),
    INDEX idx_equipment_location (location)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS campus_events (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_code VARCHAR(40) NOT NULL,
    title VARCHAR(160) NOT NULL,
    description TEXT NULL,
    event_type ENUM('ACADEMIC', 'COMMUNITY', 'CAREER', 'ARTS', 'SPORTS', 'OTHER')
        NOT NULL DEFAULT 'OTHER',
    starts_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    venue VARCHAR(160) NOT NULL,
    classroom_id BIGINT UNSIGNED NULL,
    capacity INT UNSIGNED NOT NULL DEFAULT 0,
    created_by CHAR(36) NULL,
    status ENUM('SCHEDULED', 'CANCELLED', 'COMPLETED') NOT NULL DEFAULT 'SCHEDULED',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_campus_events_code UNIQUE (event_code),
    CONSTRAINT uq_campus_events_title_start UNIQUE (title, starts_at),
    CONSTRAINT chk_campus_events_time CHECK (ends_at > starts_at),
    CONSTRAINT fk_campus_events_classroom FOREIGN KEY (classroom_id)
        REFERENCES classrooms (id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_campus_events_creator FOREIGN KEY (created_by)
        REFERENCES users (id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_campus_events_start_status (starts_at, status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS event_registrations (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT UNSIGNED NOT NULL,
    user_id CHAR(36) NOT NULL,
    status ENUM('REGISTERED', 'CANCELLED', 'ATTENDED') NOT NULL DEFAULT 'REGISTERED',
    registered_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_event_registrations_user UNIQUE (event_id, user_id),
    CONSTRAINT fk_event_registrations_event FOREIGN KEY (event_id)
        REFERENCES campus_events (id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_event_registrations_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_event_registrations_status (event_id, status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS resource_bookings (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    resource_type ENUM('CLASSROOM', 'LABORATORY', 'EQUIPMENT') NOT NULL,
    classroom_id BIGINT UNSIGNED NULL,
    laboratory_id BIGINT UNSIGNED NULL,
    equipment_id BIGINT UNSIGNED NULL,
    starts_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    purpose VARCHAR(500) NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'DECLINED', 'CANCELLED', 'COMPLETED')
        NOT NULL DEFAULT 'PENDING',
    reviewed_by CHAR(36) NULL,
    reviewed_at DATETIME NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_resource_bookings_time CHECK (ends_at > starts_at),
    CONSTRAINT chk_resource_bookings_target CHECK (
        (resource_type = 'CLASSROOM' AND classroom_id IS NOT NULL
            AND laboratory_id IS NULL AND equipment_id IS NULL)
        OR (resource_type = 'LABORATORY' AND laboratory_id IS NOT NULL
            AND classroom_id IS NULL AND equipment_id IS NULL)
        OR (resource_type = 'EQUIPMENT' AND equipment_id IS NOT NULL
            AND classroom_id IS NULL AND laboratory_id IS NULL)
    ),
    CONSTRAINT fk_resource_bookings_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_resource_bookings_reviewer FOREIGN KEY (reviewed_by)
        REFERENCES users (id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_resource_bookings_classroom FOREIGN KEY (classroom_id)
        REFERENCES classrooms (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_resource_bookings_laboratory FOREIGN KEY (laboratory_id)
        REFERENCES laboratories (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_resource_bookings_equipment FOREIGN KEY (equipment_id)
        REFERENCES equipment (id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_resource_bookings_user_status (user_id, status),
    INDEX idx_resource_bookings_classroom_time (classroom_id, starts_at, ends_at, status),
    INDEX idx_resource_bookings_laboratory_time (laboratory_id, starts_at, ends_at, status),
    INDEX idx_resource_bookings_equipment_time (equipment_id, starts_at, ends_at, status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    notification_type ENUM('BOOKING', 'EVENT', 'EQUIPMENT', 'SYSTEM') NOT NULL DEFAULT 'SYSTEM',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_notifications_user_read_created (user_id, is_read, created_at)
) ENGINE=InnoDB;

-- Internal storage used by the generic REST record API and its bearer sessions.
CREATE TABLE IF NOT EXISTS campus_records (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    module VARCHAR(40) NOT NULL,
    data JSON NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
        ON UPDATE CURRENT_TIMESTAMP(6),
    INDEX idx_campus_records_module_created (module, created_at),
    INDEX idx_campus_records_module_id (module, id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS campus_booking_guard (
    id TINYINT NOT NULL PRIMARY KEY
) ENGINE=InnoDB;

INSERT IGNORE INTO campus_booking_guard (id) VALUES (1);

CREATE TABLE IF NOT EXISTS auth_sessions (
    token_hash CHAR(64) NOT NULL PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_auth_sessions_expiration (expires_at),
    CONSTRAINT fk_auth_sessions_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

-- Bridge table for registrations created through the generic /api/events endpoint.
CREATE TABLE IF NOT EXISTS campus_event_registrations (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    event_id VARCHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_campus_event_registrations_user UNIQUE (event_id, user_id),
    CONSTRAINT fk_campus_event_registrations_record FOREIGN KEY (event_id)
        REFERENCES campus_records (id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_campus_event_registrations_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

INSERT IGNORE INTO users (id, email, full_name, password_hash, role, status) VALUES
('00000000-0000-4000-8000-000000000001', 'admin@smartcampus.edu', 'Campus Administrator',
 'DISABLED', 'ADMIN', 'ACTIVE'),
('00000000-0000-4000-8000-000000000002', 'maya.thompson@smartcampus.edu', 'Maya Thompson',
 'DISABLED', 'FACULTY', 'ACTIVE'),
('00000000-0000-4000-8000-000000000003', 'daniel.kim@smartcampus.edu', 'Daniel Kim',
 'DISABLED', 'FACULTY', 'ACTIVE'),
('00000000-0000-4000-8000-000000000004', 'olivia.chen@smartcampus.edu', 'Olivia Chen',
 'DISABLED', 'STUDENT', 'ACTIVE'),
('00000000-0000-4000-8000-000000000005', 'ethan.williams@smartcampus.edu', 'Ethan Williams',
 'DISABLED', 'STUDENT', 'ACTIVE');

INSERT IGNORE INTO faculty
(id, user_id, employee_number, full_name, email, department, title, office, status) VALUES
(2001, '00000000-0000-4000-8000-000000000002', 'FAC-001', 'Maya Thompson',
 'maya.thompson@smartcampus.edu', 'Computer Science', 'Associate Professor', 'North Hall 402', 'ACTIVE'),
(2002, '00000000-0000-4000-8000-000000000003', 'FAC-002', 'Daniel Kim',
 'daniel.kim@smartcampus.edu', 'Engineering', 'Professor', 'Tech Center 218', 'ACTIVE');

INSERT IGNORE INTO students
(id, user_id, student_number, full_name, email, program, year_of_study, status, admission_date) VALUES
(1001, '00000000-0000-4000-8000-000000000004', 'STU-2024-0182', 'Olivia Chen',
 'olivia.chen@smartcampus.edu', 'Computer Science', 3, 'ACTIVE', '2024-08-20'),
(1002, '00000000-0000-4000-8000-000000000005', 'STU-2023-0094', 'Ethan Williams',
 'ethan.williams@smartcampus.edu', 'Business Analytics', 4, 'ACTIVE', '2023-08-21'),
(1003, NULL, 'STU-2025-0241', 'Amara Okafor',
 'amara.okafor@smartcampus.edu', 'Data Science', 2, 'ACTIVE', '2025-08-19'),
(1004, NULL, 'STU-2024-0157', 'Noah Patel',
 'noah.patel@smartcampus.edu', 'Computer Science', 3, 'ON_LEAVE', '2024-08-20');

INSERT IGNORE INTO courses
(id, course_code, name, department, instructor_id, credits, capacity, description, status) VALUES
(3001, 'CS 301', 'Data Structures and Algorithms', 'Computer Science', 2001, 4.0, 90,
 'Core algorithms, data structures, and complexity analysis.', 'ACTIVE'),
(3002, 'EN 225', 'Sustainable Systems Design', 'Engineering', 2002, 4.0, 70,
 'Systems design methods for sustainable engineering.', 'ACTIVE'),
(3003, 'DS 210', 'Applied Data Science', 'Data Science', 2001, 3.0, 75,
 'Practical data analysis, visualization, and modeling.', 'ACTIVE');

INSERT IGNORE INTO student_courses (student_id, course_id, semester, grade, status) VALUES
(1001, 3001, 'Fall 2026', NULL, 'ENROLLED'),
(1001, 3003, 'Fall 2026', NULL, 'ENROLLED'),
(1002, 3002, 'Fall 2026', NULL, 'ENROLLED'),
(1003, 3003, 'Fall 2026', NULL, 'ENROLLED');

INSERT IGNORE INTO classrooms
(id, room_code, building, capacity, room_type, equipment_notes, status) VALUES
(4001, 'NH-204', 'North Hall', 48, 'SEMINAR_ROOM', 'Projector, whiteboard', 'AVAILABLE'),
(4002, 'IA-001', 'Innovation Center', 220, 'AUDITORIUM', 'AV system, lecture capture', 'AVAILABLE'),
(4003, 'WW-118', 'West Wing', 32, 'CLASSROOM', 'Smart display', 'AVAILABLE');

INSERT IGNORE INTO laboratories
(id, lab_code, name, building, classroom_id, specialization, capacity, supervisor_id, status) VALUES
(5001, 'LAB-ROBOTICS', 'AI and Robotics Lab', 'Tech Center', NULL,
 'Artificial Intelligence and Robotics', 28, 2002, 'AVAILABLE'),
(5002, 'LAB-HCI', 'Human-Computer Interaction Lab', 'North Hall', NULL,
 'User experience research', 16, 2001, 'IN_USE'),
(5003, 'LAB-MOLECULAR', 'Molecular Sciences Lab', 'Science Block', NULL,
 'Molecular biology', 24, NULL, 'MAINTENANCE');

INSERT IGNORE INTO equipment
(id, asset_tag, name, category, quantity, location, classroom_id, laboratory_id, status, purchased_on) VALUES
(6001, 'IT-00482', 'MacBook Pro 14-inch', 'Computing', 12, 'Media Lab', NULL, NULL, 'AVAILABLE', '2025-08-01'),
(6002, 'AV-00109', 'Epson EB-X49 Projector', 'Audio Visual', 1, 'North Hall 204', 4001, NULL, 'AVAILABLE', '2024-10-12'),
(6003, 'EN-00773', 'Arduino Starter Kit', 'Electronics', 18, 'AI and Robotics Lab', NULL, 5001, 'IN_USE', '2025-01-15'),
(6004, 'EN-00311', 'Ultimaker S3 3D Printer', 'Fabrication', 2, 'Maker Space', NULL, NULL, 'MAINTENANCE', '2023-09-10');

INSERT IGNORE INTO campus_events
(id, event_code, title, description, event_type, starts_at, ends_at, venue, classroom_id, capacity, created_by, status) VALUES
(7001, 'EV-2026-001', 'Campus Innovation Showcase',
 'Student and faculty demonstrations of campus research and projects.', 'ACADEMIC',
 '2026-12-04 10:00:00', '2026-12-04 15:00:00', 'Innovation Center', 4002, 300,
 '00000000-0000-4000-8000-000000000002', 'SCHEDULED'),
(7002, 'EV-2026-002', 'Winter Welcome Social',
 'A community gathering with food, music, and student club activities.', 'COMMUNITY',
 '2026-12-06 17:30:00', '2026-12-06 20:30:00', 'University Green', NULL, 500,
 '00000000-0000-4000-8000-000000000001', 'SCHEDULED'),
(7003, 'EV-2026-003', 'Future Careers in Tech',
 'Career panel with local technology employers and alumni.', 'CAREER',
 '2026-12-08 13:00:00', '2026-12-08 16:00:00', 'North Hall Auditorium', NULL, 180,
 '00000000-0000-4000-8000-000000000003', 'SCHEDULED');

INSERT IGNORE INTO event_registrations (id, event_id, user_id, status) VALUES
(8001, 7001, '00000000-0000-4000-8000-000000000004', 'REGISTERED'),
(8002, 7001, '00000000-0000-4000-8000-000000000005', 'REGISTERED'),
(8003, 7002, '00000000-0000-4000-8000-000000000004', 'REGISTERED');

INSERT IGNORE INTO resource_bookings
(id, user_id, resource_type, classroom_id, laboratory_id, equipment_id,
 starts_at, ends_at, purpose, status, reviewed_by, reviewed_at) VALUES
(9001, '00000000-0000-4000-8000-000000000004', 'CLASSROOM', 4001, NULL, NULL,
 '2026-12-02 10:00:00', '2026-12-02 12:00:00', 'CS 301 study session', 'PENDING', NULL, NULL),
(9002, '00000000-0000-4000-8000-000000000003', 'LABORATORY', NULL, 5001, NULL,
 '2026-12-02 13:00:00', '2026-12-02 15:30:00', 'Senior design workshop', 'APPROVED',
 '00000000-0000-4000-8000-000000000001', '2026-11-30 14:00:00'),
(9003, '00000000-0000-4000-8000-000000000005', 'EQUIPMENT', NULL, NULL, 6001,
 '2026-12-03 14:00:00', '2026-12-03 16:00:00', 'Data science project recording', 'PENDING', NULL, NULL);

INSERT IGNORE INTO notifications
(id, user_id, title, message, notification_type, is_read, created_at) VALUES
(10001, '00000000-0000-4000-8000-000000000001', 'Booking request needs review',
 'North Hall 204 booking requested by Olivia Chen.', 'BOOKING', FALSE, '2026-12-01 09:00:00'),
(10002, '00000000-0000-4000-8000-000000000004', 'Event registration confirmed',
 'You are registered for Campus Innovation Showcase.', 'EVENT', FALSE, '2026-12-01 09:15:00'),
(10003, '00000000-0000-4000-8000-000000000003', 'Equipment maintenance due',
 'Ultimaker S3 3D Printer requires service.', 'EQUIPMENT', TRUE, '2026-11-30 16:30:00');

-- Seed the generic REST view from the normalized tables so the React modules share the database demo records.
INSERT IGNORE INTO campus_records (id, module, data)
SELECT CAST(c.id AS CHAR), 'courses',
       JSON_OBJECT('code', c.course_code, 'name', c.name, 'department', c.department,
                   'instructor', COALESCE(f.full_name, 'Unassigned'), 'credits', c.credits,
                   'enrolled', (SELECT COUNT(*) FROM student_courses sc
                                WHERE sc.course_id = c.id AND sc.status = 'ENROLLED'))
FROM courses c
LEFT JOIN faculty f ON f.id = c.instructor_id;

INSERT IGNORE INTO campus_records (id, module, data)
SELECT CAST(c.id AS CHAR), 'classrooms',
       JSON_OBJECT('name', c.room_code, 'building', c.building, 'capacity', c.capacity,
                   'resourceId', CAST(c.id AS CHAR),
                   'type', CASE c.room_type
                       WHEN 'LECTURE_HALL' THEN 'Lecture hall'
                       WHEN 'SEMINAR_ROOM' THEN 'Seminar room'
                       WHEN 'AUDITORIUM' THEN 'Auditorium'
                       ELSE 'Classroom' END,
                   'equipment', COALESCE(c.equipment_notes, ''),
                   'status', CASE c.status
                       WHEN 'AVAILABLE' THEN 'Available'
                       WHEN 'IN_USE' THEN 'In use'
                       ELSE 'Maintenance' END)
FROM classrooms c;

INSERT IGNORE INTO campus_records (id, module, data)
SELECT CAST(l.id AS CHAR), 'laboratories',
       JSON_OBJECT('name', l.name, 'building', l.building, 'resourceId', CAST(l.id AS CHAR),
                   'specialization', l.specialization,
                   'capacity', l.capacity, 'supervisor', COALESCE(f.full_name, 'Unassigned'),
                   'status', CASE l.status
                       WHEN 'AVAILABLE' THEN 'Available'
                       WHEN 'IN_USE' THEN 'In use'
                       ELSE 'Maintenance' END)
FROM laboratories l
LEFT JOIN faculty f ON f.id = l.supervisor_id;

INSERT IGNORE INTO campus_records (id, module, data)
SELECT CAST(e.id AS CHAR), 'equipment',
       JSON_OBJECT('name', e.name, 'assetId', e.asset_tag, 'resourceId', CAST(e.id AS CHAR),
                   'category', e.category,
                   'location', e.location, 'quantity', e.quantity,
                   'status', CASE e.status
                       WHEN 'AVAILABLE' THEN 'Available'
                       WHEN 'IN_USE' THEN 'In use'
                       ELSE 'Maintenance' END)
FROM equipment e;

INSERT IGNORE INTO campus_records (id, module, data)
SELECT CAST(e.id AS CHAR), 'events',
       JSON_OBJECT('name', e.title, 'date', DATE_FORMAT(e.starts_at, '%Y-%m-%d'),
                   'time', DATE_FORMAT(e.starts_at, '%H:%i'), 'location', e.venue,
                   'category', CASE e.event_type
                       WHEN 'ACADEMIC' THEN 'Academic'
                       WHEN 'CAREER' THEN 'Career'
                       WHEN 'ARTS' THEN 'Arts & culture'
                       WHEN 'SPORTS' THEN 'Sports'
                       ELSE 'Community' END,
                   'attendees', (SELECT COUNT(*) FROM event_registrations r
                                 WHERE r.event_id = e.id AND r.status = 'REGISTERED'))
FROM campus_events e;

INSERT IGNORE INTO campus_records (id, module, data)
SELECT CAST(n.id AS CHAR), 'notifications',
       JSON_OBJECT('title', n.title, 'detail', n.message,
                   'time', DATE_FORMAT(n.created_at, '%b %e, %Y'),
                   'type', LOWER(n.notification_type), 'read', n.is_read)
FROM notifications n;
