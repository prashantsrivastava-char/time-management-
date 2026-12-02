# Changelog

All notable changes to **Time Management for Educational Institutions** are documented in this file.

## [1.0.0] - 2026-12-02

### Added
- Role-based authentication and authorization (`ADMIN`, `FACULTY`, `STUDENT`) using Spring Security 6, session-based login, CSRF protection, and BCrypt hashing.
- Normalized MySQL 8 schema (`src/main/resources/sql/schema.sql`) covering departments, classrooms, cohorts, courses, users, faculty course assignments, student enrollments, timetable entries, class sessions, attendance records, academic activities, and audit logs.
- Admin dashboard with live database counts, attendance overview, upcoming activities, and recent audit logs.
- User management with pagination, search/filtering, duplicate email/institutional ID validation, and safe deactivation instead of destructive deletion.
- Academic structure management (departments, courses, classrooms, student cohorts, faculty assignments, student enrollments).
- Timetable scheduling with server-side conflict detection across faculty, classrooms, and student cohorts (`existing.start < new.end AND existing.end > new.start`), plus weekly grid visualization.
- Faculty teaching workload calculation from active scheduled classes with interval merging to avoid double-counting overlapping slots.
- Faculty attendance workflow (mark/update `PRESENT`, `LATE`, `ABSENT` for assigned classes only) with audit tracking and duplicate-record prevention.
- Student portal with personal weekly timetable, course-wise attendance percentages, low-attendance alerts, and upcoming activities.
- Filterable reports, print-friendly report view, and formula-safe CSV export.
- Safe environment-variable admin bootstrap (`BootstrapInitializer`) and development-only sample data seeder (`dev` profile).
- Automated JUnit 5, Mockito, and Spring Boot MockMvc test suite.
