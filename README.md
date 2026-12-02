# Time Management for Educational Institutions

A centralized academic scheduling, faculty workload tracking, attendance management, and institutional activity portal built with **Java**, **Spring Boot 3.5.9**, **Spring Security 6**, **Spring Data JPA**, **Thymeleaf**, **Bootstrap 5**, and **MySQL 8**.

---

## 1. Project Description

Educational institutions need a reliable platform to coordinate class schedules across departments, classrooms, instructors, and student batches while keeping attendance records accurate and accessible. This monolithic Spring MVC web application centralizes timetabling, prevents overlapping resource bookings, calculates faculty scheduled teaching hours, streamlines attendance marking, and delivers role-specific dashboards for **Administrators**, **Faculty**, and **Students**.

---

## 2. Problem Statement

Traditional spreadsheet-driven or manual scheduling workflows suffer from:
- Double-booked classrooms, instructors, or student sections due to lack of overlap checks.
- Difficulty aggregating faculty teaching hours accurately across multiple weekdays and courses.
- Paper-based or fragmented attendance registers that delay low-attendance detection.
- Lack of role-scoped access control separating institutional administration, instructor grading/attendance duties, and private student records.

---

## 3. Project Objectives

- Provide secure, role-based session authentication (`ADMIN`, `FACULTY`, `STUDENT`) with BCrypt password hashing and CSRF protection.
- Enforce server-side scheduling conflict detection across faculty members, classrooms, and student cohorts.
- Calculate faculty scheduled teaching hours accurately using non-overlapping interval merging.
- Enable faculty to mark and update attendance only for their assigned classes while preserving an audit trail.
- Give students immediate visibility into their personal timetable, attendance percentages, and low-attendance alerts.

---

## 4. Key Features

- **Admin Dashboard:** Real-time counts from MySQL (active students, faculty, courses, departments, today's scheduled classes), institution attendance overview, upcoming published activities, and recent administrative audit logs.
- **User Management:** Paginated user directory with search/filtering by name, email, institutional ID, role, department, and active status; duplicate email/ID validation; safe account activation/deactivation preserving historical records.
- **Academic Structure Management:** Manage departments, courses, classrooms, student cohorts/sections, faculty-to-course assignments, and student enrollments.
- **Timetable & Conflict Detection:** Create, edit, cancel, and restore weekly class schedules with interactive weekday grid views, multi-resource filters, and strict backend overlap detection (`existing.startTime < newEndTime AND existing.endTime > newStartTime`).
- **Faculty Scheduled Teaching Hours:** Daily and weekly teaching workload calculation derived from active timetable periods with interval merging (explicitly distinguished from non-teaching employment hours).
- **Attendance Management:** Session-based attendance marking (`PRESENT`, `LATE`, `ABSENT`) restricted to assigned faculty, duplicate prevention (`(class_session_id, student_id)`), audit history (`markedBy`, `updatedBy`, `audit_logs`), and consistent percentage calculation.
- **Student Portal:** Personal weekly timetable, today's classes, course-wise attendance breakdown, date-filtered attendance history, and automatic alerts when below the configurable attendance threshold (default `75%`).
- **Academic Activities & Announcements:** Draft, publish, and archive announcements targeted by audience (`ALL`, `FACULTY`, `STUDENTS`) and department, with automatic expiration indicators.
- **Reports & Exports:** Course-wise attendance summaries, low-attendance student lists, faculty workload summaries, date-range attendance logs, print-friendly report view (`/reports/print`), and polymorphic CSV/JSON exports (`/reports/export/attendance?format=csv|json`).
- **iCalendar Timetable Feed & Jakarta Servlets:** Native `HttpServlet` endpoints serving RFC 5545 `.ics` calendar downloads (`/servlet/timetable-feed?format=ics`) for Google/Outlook/Apple Calendar and Admin live JSON diagnostics (`/servlet/system-diagnostics`).
- **Pure JDBC Analytics & Concurrency Console:** `/admin/diagnostics` displays pure-JDBC SQL analytics (`JdbcAnalyticsDao`), `DatabaseMetaData`, `ReentrantLock` scheduling lock metrics (`SchedulingLockManager`), and `ExecutorService` worker telemetry (`AsyncTelemetryAndTaskService`).
- **Live Pre-Save Conflict Checker:** Interactive **Check Conflicts Now** preview on the timetable scheduler form (`POST /admin/timetable/check-conflict`).

---

## 5. User Roles & Permissions

| Role | Permitted Capabilities | Access Restrictions |
|---|---|---|
| **ADMIN** | Manage users, departments, courses, classrooms, cohorts, assignments, enrollments, timetables, activities, workload summaries, and institution-wide reports. | Cannot deactivate their own currently signed-in admin account. |
| **FACULTY** | View assigned teaching schedule, mark/update attendance for assigned classes only, view own scheduled teaching hours, view faculty/all activities, view and export attendance reports scoped to their own classes. | Cannot access `/admin/**`, `/student/**`, or mark/view attendance for another instructor's classes. |
| **STUDENT** | View personal weekly timetable, today's classes, own course-wise attendance percentages, attendance history, low-attendance warnings, and student/all activities. | Cannot access `/admin/**`, `/faculty/**`, `/reports/**`, or another student's records. |

---

## 6. Technology Stack

- **Language:** Java (compiled with `--release 21` bytecode target; tested on JDK 25 LTS)
- **Backend Framework:** Spring Boot `3.5.9` (Spring MVC, Spring Data JPA, Spring Security 6, Bean Validation, Actuator)
- **Database:** MySQL 8 (H2 in MySQL compatibility mode used for isolated automated tests)
- **ORM:** Hibernate 6 / Spring Data JPA
- **Frontend:** HTML5, CSS3, JavaScript, Bootstrap `5.3.3`, Bootstrap Icons `1.11.3`, Thymeleaf
- **Build Tool:** Apache Maven `3.9.9` via included Maven Wrapper (`mvnw` / `mvnw.cmd`)
- **Testing:** JUnit 5, Mockito, Spring Boot Test (`MockMvc`, Spring Security Test)

---

## 7. Architecture Overview

The application uses a layered monolithic Spring MVC architecture:

```text
Browser (Bootstrap 5 + Thymeleaf)
        │  HTTP / Session Cookie + CSRF Token
        ▼
Spring Security Filter Chain (BCrypt + Role Matchers)
        │
        ▼
Controllers (com.edutime.controller) ──► DTO Validation (@Valid)
        │
        ▼
Services (com.edutime.service) ─────────► @Transactional Business Rules & Conflict Detection
        │
        ▼
Repositories (com.edutime.repository) ──► Spring Data JPA + Fetch Joins
        │
        ▼
MySQL 8 Database (edu_time_db)
```

---

## 8. Project Folder Structure

```text
edu-time-management/
├── .github/workflows/ci.yml
├── .mvn/wrapper/maven-wrapper.properties
├── docs/
│   ├── ER_DIAGRAM.md
│   ├── PROJECT_REPORT.md
│   ├── SCREENSHOTS.md
│   └── TESTING.md
├── src/
│   ├── main/
│   │   ├── java/com/edutime/
│   │   │   ├── EduTimeApplication.java
│   │   │   ├── config/          (AppProperties, SecurityConfig, BootstrapInitializer, DemoDataInitializer)
│   │   │   ├── controller/      (Auth, Admin, Faculty, Student, Report controllers)
│   │   │   ├── dto/             (Form & summary DTOs)
│   │   │   ├── entity/          (JPA entities & enums)
│   │   │   ├── exception/       (Custom exceptions & GlobalExceptionHandler)
│   │   │   ├── repository/      (Spring Data JPA repositories)
│   │   │   ├── security/        (CustomUserDetails, UserDetailsService, SuccessHandler)
│   │   │   └── service/         (Business logic, conflict detection, workload, attendance, reports)
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── application-dev.properties
│   │       ├── sql/schema.sql
│   │       ├── static/css/app.css
│   │       ├── static/js/app.js
│   │       └── templates/       (Thymeleaf layouts, auth, admin, faculty, student, shared, error)
│   └── test/
│       ├── java/com/edutime/    (Unit & MockMvc integration tests)
│       └── resources/application-test.properties
├── .env.example
├── .gitignore
├── CHANGELOG.md
├── CONTRIBUTING.md
├── Dockerfile
├── docker-compose.yml
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

---

## 9. Database Design & ER Diagram

The normalized MySQL 8 schema is provided in [src/main/resources/sql/schema.sql](src/main/resources/sql/schema.sql). A full ER diagram and schema design rationale are documented in [docs/ER_DIAGRAM.md](docs/ER_DIAGRAM.md).

Core tables:
- `departments`, `classrooms`, `cohorts`, `courses`
- `users` (with `role`, optional `department_id`, optional `cohort_id`)
- `faculty_course_assignments`, `student_enrollments`
- `timetable_entries` (with `@Version` optimistic locking and weekday/resource indexes)
- `class_sessions`, `attendance_records` (unique `(class_session_id, student_id)`)
- `academic_activities`, `audit_logs`

---

## 10. Prerequisites (Windows)

- **Java JDK 21+** (verify with `java -version`)
- **MySQL Server 8.0+** running locally on port `3306` (verify with `mysql --version`)
- **Maven:** Not required globally; the included `mvnw.cmd` automatically downloads Apache Maven `3.9.9` on first run.
- **Git** (optional, for version control)

---

## 11. Installation & MySQL Database Setup

1. Clone or open the project folder `edu-time-management`.
2. Open MySQL Command Line Client or MySQL Workbench and initialize the schema:

```sql
SOURCE C:/Users/Sahil/.gemini/antigravity/scratch/edu-time-management/src/main/resources/sql/schema.sql;
```

*(Alternatively, when running with `SPRING_PROFILES_ACTIVE=dev`, Hibernate `ddl-auto=update` creates/updates tables automatically once the database exists or `createDatabaseIfNotExist=true` is in `DB_URL`.)*

---

## 12. Environment Variable Configuration

Copy `.env.example` to `.env` (never commit `.env`) or export environment variables in PowerShell before running.

| Variable | Description | Example |
|---|---|---|
| `DB_URL` | MySQL 8 JDBC URL | `jdbc:mysql://localhost:3306/edu_time_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `DB_USERNAME` | MySQL username | `root` |
| `DB_PASSWORD` | MySQL password | *(your local MySQL password)* |
| `SPRING_PROFILES_ACTIVE` | `prod` (default) or `dev` | `dev` |
| `APP_BOOTSTRAP_ADMIN_EMAIL` | Initial admin email on clean DB | `admin@institution.edu` |
| `APP_BOOTSTRAP_ADMIN_PASSWORD` | Initial admin password (min 8 chars) | *(strong password)* |
| `APP_BOOTSTRAP_ADMIN_NAME` | Initial admin display name | `System Administrator` |
| `APP_ATTENDANCE_MIN_PERCENTAGE` | Low-attendance warning threshold | `75.0` |
| `APP_ATTENDANCE_COUNT_LATE_AS_PRESENT` | Treat `LATE` as attended | `true` |
| `APP_COOKIE_SECURE` | Set `true` behind HTTPS | `false` |

---

## 13. How to Run on Windows (PowerShell)

### Option A: Safe First-Time Setup (Production-style, Clean Database)

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:SPRING_PROFILES_ACTIVE="prod"
$env:APP_BOOTSTRAP_ADMIN_EMAIL="admin@institution.edu"
$env:APP_BOOTSTRAP_ADMIN_PASSWORD="YourStrongPassword123!"

.\mvnw.cmd spring-boot:run
```

Then open `http://localhost:8080/login` in your browser.

### Option B: Local Development Demo Mode (`dev` Profile)

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:SPRING_PROFILES_ACTIVE="dev"

.\mvnw.cmd spring-boot:run
```

> **Development-Only Notice:** When `SPRING_PROFILES_ACTIVE=dev` is used on an empty database, `DemoDataInitializer` seeds sample departments, courses, classrooms, cohorts, timetable entries, attendance sessions, activities, and local demo accounts hashed with BCrypt. **Never enable the `dev` profile in production.**

#### Development-Only Demo Accounts (Active only when `dev` profile seeds data)
- **Admin:** `admin.demo@edutime.local`
- **Faculty:** `priya.nair@edutime.local`, `arjun.mehta@edutime.local`, `sneha.kulkarni@edutime.local`
- **Student:** `aarav.sharma@edutime.local`, `ananya.verma@edutime.local`, `rohan.iyer@edutime.local`
- **Local Dev Password:** `DemoPass@2026`

---

## 14. How to Run Automated Tests

Tests run against an isolated in-memory H2 database (`application-test.properties`) and never modify your local MySQL database:

```powershell
.\mvnw.cmd test
```

To build the executable JAR after running all tests:

```powershell
.\mvnw.cmd clean package
```

See [docs/TESTING.md](docs/TESTING.md) for the complete breakdown of unit and integration test suites.

---

## 15. Sample Workflows

1. **Admin:** Sign in -> Create departments, courses, classrooms, and cohorts -> Create Faculty & Student accounts -> Assign faculty & enroll students -> Schedule classes in `/admin/timetable/new` (overlapping faculty, room, or cohort slots are rejected with detailed conflict diagnostics) -> Monitor faculty teaching hours in `/admin/workload` and publish activities.
2. **Faculty:** Sign in -> View today's teaching schedule on `/faculty/dashboard` -> Click **Mark Today** (or open `/faculty/attendance`) -> Mark students `PRESENT`, `LATE`, or `ABSENT` with optional remarks -> Save or update session attendance -> Review scoped reports and CSV export.
3. **Student:** Sign in -> View today's timetable, overall attendance percentage, and any low-attendance alerts on `/student/dashboard` -> Inspect weekly timetable on `/student/timetable` -> Filter attendance history by course and date range on `/student/attendance`.

---

## 16. Known Limitations

- **Concurrent Timetable Creation:** Concurrent *updates* to an existing entry are protected by JPA `@Version` optimistic locking, while concurrent *new* overlapping inserts rely on application-level transaction checks (MySQL standard `UNIQUE` constraints cannot natively express arbitrary `[start_time, end_time)` overlap exclusion).
- **Recurring Holiday Exceptions:** Timetable entries represent recurring weekly academic schedules; individual session dates are recorded in `class_sessions` only when faculty log attendance.
- **Teaching Hours Scope:** Faculty workload reports **scheduled classroom teaching hours** only, not office hours, grading, or research hours.

---

## 17. Future Enhancements

- Add academic calendar holiday exclusions and substitute-faculty assignment per individual `ClassSession`.
- Add password reset / self-service profile password change workflow.
- Add database-level advisory locking or PostgreSQL exclusion constraints if deployed on PostgreSQL.

---

## 18. Contribution Guidelines

See [CONTRIBUTING.md](CONTRIBUTING.md) for branch, code quality, and testing expectations.

---

## 19. Screenshots

See [docs/SCREENSHOTS.md](docs/SCREENSHOTS.md) for instructions on capturing and organizing live application screenshots after running locally with MySQL.
