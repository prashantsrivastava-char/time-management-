# Project Report: Time Management for Educational Institutions

## 1. Executive Summary
**Time Management for Educational Institutions** is a monolithic Spring Boot 3.x + Thymeleaf + MySQL 8 web application designed to centralize academic timetabling, scheduling conflict prevention, faculty teaching hour calculation, student attendance tracking, and institutional activity announcements.

## 2. Problem Statement & Objectives
Educational institutions frequently manage timetables, room allocations, faculty teaching loads, and attendance in fragmented spreadsheets or manual registers, leading to double-booked classrooms, overlapping faculty lectures, inaccurate workload summaries, and delayed visibility into low student attendance.

**Core Objectives:**
- Enforce role-based access control for **Admin**, **Faculty**, and **Student** users.
- Eliminate double-booking of faculty, classrooms, and student cohorts via deterministic server-side overlap detection.
- Compute scheduled faculty teaching hours accurately without double-counting overlapping slots.
- Simplify session-based attendance marking while enforcing instructor ownership and auditability.
- Provide students real-time access to personal timetables, attendance percentages, and low-attendance warnings.

## 3. System Architecture
The application follows a clean 3-tier Spring MVC architecture:
- **Presentation Layer:** Thymeleaf server-rendered HTML5 templates styled with Bootstrap 5 and custom CSS/JS (`src/main/resources/templates`, `src/main/resources/static`).
- **Controller Layer:** Thin MVC controllers handling HTTP requests, bean validation (`@Valid`), flash feedback, and role-scoped authorization.
- **Service Layer:** Transactional business logic (`TimetableService`, `FacultyWorkloadService`, `AttendanceService`, `UserService`, `AcademicStructureService`, `AcademicActivityService`, `DashboardAndReportService`, `AuditLogService`).
- **Persistence Layer:** Spring Data JPA repositories backed by MySQL 8 (and H2 in MySQL compatibility mode for isolated automated tests).

## 4. Core Algorithms & Policies

### 4.1 Scheduling Conflict Detection (`TimetableService`)
Before saving any `ACTIVE` timetable entry, the backend validates `startTime < endTime` and queries all `ACTIVE` entries on the same `dayOfWeek` matching the overlap condition:

$$\text{existing.startTime} < \text{newEndTime} \;\land\; \text{existing.endTime} > \text{newStartTime}$$

for any shared resource (`faculty_id`, `classroom_id`, or `cohort_id`). Adjacent periods (e.g., `09:00–10:30` and `10:30–12:00`) satisfy `10:30 > 10:30 == false` and are permitted.

**Concurrency Limitations & Mitigation:**
`TimetableEntry` uses JPA `@Version` optimistic locking for concurrent edits on an existing row. Because SQL unique constraints cannot natively enforce arbitrary time-range non-overlap in standard MySQL tables, simultaneous *new* overlapping inserts under extreme concurrency could race unless serialized by a table lock or application-level synchronization. For single-campus administrative scheduling this risk is low, and it is documented for future enhancement (e.g., pessimistic resource locking or database-level interval exclusion).

### 4.2 Faculty Scheduled Teaching Hours (`FacultyWorkloadService`)
- Calculated solely from `ACTIVE` `TimetableEntry` records.
- Clearly labeled across the UI as **Scheduled Teaching Hours** (excluding unscheduled administrative, research, or office hours).
- Uses an interval-merging algorithm per weekday so overlapping entries are never double-counted.

### 4.3 Attendance Calculation Policy (`AttendanceService`)
- Formula:
  $$\text{Attendance Percentage} = \left(\frac{\text{Attended Sessions}}{\text{Total Recorded Sessions}}\right) \times 100$$
- **LATE Policy:** `LATE` marks are treated as attended (`PRESENT + LATE`) by default (`app.attendance.count-late-as-present=true`) while tracked separately in count breakdowns.
- **Zero-Session Guard:** When `Total Recorded Sessions == 0`, percentage returns `0.0` (displayed as `N/A` in tables) with no division-by-zero errors.
- **Audit Trail:** Every attendance save/update records `markedBy`, `markedAt`, `updatedBy`, `updatedAt`, and an entry in `audit_logs`.

## 5. Security Controls
- Passwords hashed with `BCryptPasswordEncoder(12)`.
- Session-based authentication with `HttpOnly` and `SameSite=Lax` cookies, session fixation migration, and Spring Security CSRF protection on all state-changing `POST` forms.
- Server-side ownership checks prevent horizontal privilege escalation (faculty can only open/save attendance for their own assigned classes; students only view data bound to `@AuthenticationPrincipal` user ID).
- Parameterized JPQL/JPA queries prevent SQL injection; CSV exports neutralize spreadsheet formula prefixes (`=`, `+`, `-`, `@`).
