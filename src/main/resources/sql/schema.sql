-- ============================================================================
-- Time Management for Educational Institutions - MySQL 8 Schema
-- Matches JPA Entities in com.edutime.entity (compatible with ddl-auto=validate)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS edu_time_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE edu_time_db;

CREATE TABLE IF NOT EXISTS departments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(20) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_department_code UNIQUE (code),
    CONSTRAINT uk_department_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS classrooms (
    id BIGINT NOT NULL AUTO_INCREMENT,
    room_code VARCHAR(30) NOT NULL,
    building VARCHAR(100) NOT NULL,
    capacity INT NOT NULL,
    room_type VARCHAR(30) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_classroom_room_code UNIQUE (room_code)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cohorts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(120) NOT NULL,
    department_id BIGINT NOT NULL,
    academic_term VARCHAR(60) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_cohort_code UNIQUE (code),
    CONSTRAINT fk_cohort_department FOREIGN KEY (department_id) REFERENCES departments (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    institutional_id VARCHAR(40) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    department_id BIGINT,
    cohort_id BIGINT,
    phone VARCHAR(30),
    designation VARCHAR(120),
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_email UNIQUE (email),
    CONSTRAINT uk_user_institutional_id UNIQUE (institutional_id),
    CONSTRAINT fk_user_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_user_cohort FOREIGN KEY (cohort_id) REFERENCES cohorts (id),
    INDEX idx_user_role (role),
    INDEX idx_user_department (department_id),
    INDEX idx_user_cohort (cohort_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS courses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(600),
    credits INT NOT NULL,
    department_id BIGINT NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_course_code UNIQUE (code),
    CONSTRAINT fk_course_department FOREIGN KEY (department_id) REFERENCES departments (id),
    INDEX idx_course_department (department_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS faculty_course_assignments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    faculty_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    assigned_at DATETIME(6) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    PRIMARY KEY (id),
    CONSTRAINT uk_faculty_course UNIQUE (faculty_id, course_id),
    CONSTRAINT fk_fca_faculty FOREIGN KEY (faculty_id) REFERENCES users (id),
    CONSTRAINT fk_fca_course FOREIGN KEY (course_id) REFERENCES courses (id),
    INDEX idx_fca_faculty (faculty_id),
    INDEX idx_fca_course (course_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS student_enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    enrolled_at DATETIME(6) NOT NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    PRIMARY KEY (id),
    CONSTRAINT uk_student_course UNIQUE (student_id, course_id),
    CONSTRAINT fk_se_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_se_course FOREIGN KEY (course_id) REFERENCES courses (id),
    INDEX idx_se_student (student_id),
    INDEX idx_se_course (course_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS timetable_entries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    course_id BIGINT NOT NULL,
    faculty_id BIGINT NOT NULL,
    classroom_id BIGINT NOT NULL,
    cohort_id BIGINT NOT NULL,
    day_of_week VARCHAR(15) NOT NULL,
    start_time TIME(6) NOT NULL,
    end_time TIME(6) NOT NULL,
    status VARCHAR(20) NOT NULL,
    academic_term VARCHAR(60),
    notes VARCHAR(300),
    version BIGINT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_tt_course FOREIGN KEY (course_id) REFERENCES courses (id),
    CONSTRAINT fk_tt_faculty FOREIGN KEY (faculty_id) REFERENCES users (id),
    CONSTRAINT fk_tt_classroom FOREIGN KEY (classroom_id) REFERENCES classrooms (id),
    CONSTRAINT fk_tt_cohort FOREIGN KEY (cohort_id) REFERENCES cohorts (id),
    INDEX idx_tt_day_status (day_of_week, status),
    INDEX idx_tt_faculty_day (faculty_id, day_of_week),
    INDEX idx_tt_classroom_day (classroom_id, day_of_week),
    INDEX idx_tt_cohort_day (cohort_id, day_of_week),
    INDEX idx_tt_course (course_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS class_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    timetable_entry_id BIGINT NOT NULL,
    session_date DATE NOT NULL,
    topic VARCHAR(250),
    recorded_by_id BIGINT NOT NULL,
    recorded_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_session_timetable_date UNIQUE (timetable_entry_id, session_date),
    CONSTRAINT fk_cs_timetable_entry FOREIGN KEY (timetable_entry_id) REFERENCES timetable_entries (id),
    CONSTRAINT fk_cs_recorded_by FOREIGN KEY (recorded_by_id) REFERENCES users (id),
    INDEX idx_cs_date (session_date),
    INDEX idx_cs_timetable (timetable_entry_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS attendance_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    class_session_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    status VARCHAR(15) NOT NULL,
    remarks VARCHAR(250),
    marked_by_id BIGINT NOT NULL,
    marked_at DATETIME(6) NOT NULL,
    updated_by_id BIGINT NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    version BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT uk_attendance_session_student UNIQUE (class_session_id, student_id),
    CONSTRAINT fk_ar_class_session FOREIGN KEY (class_session_id) REFERENCES class_sessions (id),
    CONSTRAINT fk_ar_student FOREIGN KEY (student_id) REFERENCES users (id),
    CONSTRAINT fk_ar_marked_by FOREIGN KEY (marked_by_id) REFERENCES users (id),
    CONSTRAINT fk_ar_updated_by FOREIGN KEY (updated_by_id) REFERENCES users (id),
    INDEX idx_ar_student (student_id),
    INDEX idx_ar_session (class_session_id),
    INDEX idx_ar_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS academic_activities (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(1500) NOT NULL,
    activity_date_time DATETIME(6) NOT NULL,
    end_date_time DATETIME(6),
    category VARCHAR(30) NOT NULL,
    target_audience VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    department_id BIGINT,
    created_by_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_aa_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_aa_created_by FOREIGN KEY (created_by_id) REFERENCES users (id),
    INDEX idx_aa_status_date (status, activity_date_time),
    INDEX idx_aa_audience (target_audience)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    actor_email VARCHAR(150) NOT NULL,
    actor_role VARCHAR(30) NOT NULL,
    action VARCHAR(60) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id BIGINT,
    details VARCHAR(800) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_audit_created (created_at),
    INDEX idx_audit_entity (entity_type, entity_id)
) ENGINE=InnoDB;
