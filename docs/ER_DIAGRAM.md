# Database Design & Entity-Relationship Diagram

## Relational Schema Overview

The MySQL 8 schema is normalized to Third Normal Form (3NF) with explicit foreign keys, unique constraints, and composite indexes for conflict detection and dashboard queries.

### Key Design Decisions

1. **Single Source of Truth for Schedules & Attendance:**
   - `timetable_entries` defines the recurring weekly schedule slot (`course`, `faculty`, `classroom`, `cohort`, `day_of_week`, `start_time`, `end_time`, `status`).
   - `class_sessions` represents an actual dated occurrence (`timetable_entry_id`, `session_date`) only when attendance is recorded, ensuring unrecorded scheduled slots are never counted in attendance denominators.
2. **Referential Integrity & Duplicate Prevention:**
   - `uk_user_email` and `uk_user_institutional_id` prevent duplicate accounts.
   - `uk_faculty_course` and `uk_student_course` prevent duplicate assignments and enrollments.
   - `uk_session_timetable_date` ensures at most one session per scheduled slot per date.
   - `uk_attendance_session_student` prevents duplicate attendance marks for the same student and session.
3. **Optimistic Locking & Concurrency:**
   - `timetable_entries` and `attendance_records` include a `@Version` column to detect concurrent modifications.
4. **Soft Deactivation:**
   - Users, courses, departments, classrooms, cohorts, and timetable entries use `active` or `status = CANCELLED` rather than cascading hard deletes, preserving historical attendance integrity.

## Entity-Relationship Diagram

```mermaid
erDiagram
    DEPARTMENTS ||--o{ USERS : "has members"
    DEPARTMENTS ||--o{ COURSES : "offers"
    DEPARTMENTS ||--o{ COHORTS : "contains"
    DEPARTMENTS ||--o{ ACADEMIC_ACTIVITIES : "scopes"
    COHORTS ||--o{ USERS : "groups students"
    COHORTS ||--o{ TIMETABLE_ENTRIES : "attends"
    CLASSROOMS ||--o{ TIMETABLE_ENTRIES : "hosts"
    COURSES ||--o{ FACULTY_COURSE_ASSIGNMENTS : "assigned via"
    COURSES ||--o{ STUDENT_ENROLLMENTS : "enrolled via"
    COURSES ||--o{ TIMETABLE_ENTRIES : "scheduled in"
    USERS ||--o{ FACULTY_COURSE_ASSIGNMENTS : "faculty teaches"
    USERS ||--o{ STUDENT_ENROLLMENTS : "student enrolls"
    USERS ||--o{ TIMETABLE_ENTRIES : "faculty instructs"
    TIMETABLE_ENTRIES ||--o{ CLASS_SESSIONS : "instantiates"
    CLASS_SESSIONS ||--o{ ATTENDANCE_RECORDS : "contains"
    USERS ||--o{ ATTENDANCE_RECORDS : "student receives"
    USERS ||--o{ ACADEMIC_ACTIVITIES : "created by"

    DEPARTMENTS {
        bigint id PK
        varchar code UK
        varchar name UK
        bit active
    }
    COHORTS {
        bigint id PK
        varchar code UK
        varchar name
        bigint department_id FK
        varchar academic_term
    }
    CLASSROOMS {
        bigint id PK
        varchar room_code UK
        varchar building
        int capacity
        varchar room_type
    }
    USERS {
        bigint id PK
        varchar institutional_id UK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar role
        bigint department_id FK
        bigint cohort_id FK
        bit active
    }
    COURSES {
        bigint id PK
        varchar code UK
        varchar name
        int credits
        bigint department_id FK
    }
    TIMETABLE_ENTRIES {
        bigint id PK
        bigint course_id FK
        bigint faculty_id FK
        bigint classroom_id FK
        bigint cohort_id FK
        varchar day_of_week
        time start_time
        time end_time
        varchar status
        bigint version
    }
    CLASS_SESSIONS {
        bigint id PK
        bigint timetable_entry_id FK
        date session_date
        varchar topic
        bigint recorded_by_id FK
    }
    ATTENDANCE_RECORDS {
        bigint id PK
        bigint class_session_id FK
        bigint student_id FK
        varchar status
        varchar remarks
        bigint marked_by_id FK
        bigint updated_by_id FK
    }
    ACADEMIC_ACTIVITIES {
        bigint id PK
        varchar title
        datetime activity_date_time
        varchar category
        varchar target_audience
        varchar status
        bigint department_id FK
    }
    AUDIT_LOGS {
        bigint id PK
        varchar actor_email
        varchar actor_role
        varchar action
        varchar entity_type
        bigint entity_id
        datetime created_at
    }
```
