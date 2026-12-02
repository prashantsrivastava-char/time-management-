# Automated Testing Guide

## Test Isolation
All automated tests execute under the `test` Spring profile (`src/test/resources/application-test.properties`) using an isolated in-memory H2 database configured with `MODE=MySQL`. Tests never touch a local or production MySQL database.

## Running the Test Suite

```powershell
.\mvnw.cmd test
```

## Verified Test Results (Executed via `.\mvnw.cmd clean package -B`)
- **Total Tests Executed:** 21
- **Failures:** 0
- **Errors:** 0
- **Skipped:** 0

### Test Suites Covered

1. **`TimetableServiceTest` (6 unit tests — Mockito + JUnit 5)**
   - Valid non-overlapping timetable creation.
   - Rejection of invalid time ranges (`start == end` and `start > end`).
   - Faculty scheduling conflict detection (`existing.start < new.end AND existing.end > new.start`).
   - Classroom scheduling conflict detection.
   - Student cohort scheduling conflict detection.
   - Allowance of adjacent non-overlapping class periods (e.g., `10:00–11:00` after `09:00–10:00`).

2. **`FacultyWorkloadServiceTest` (2 unit tests — Mockito + JUnit 5)**
   - Interval merging across overlapping timetable slots to prevent double-counting.
   - Accurate weekly hours formatting and active class counts.

3. **`AttendanceServiceTest` (4 unit tests — Mockito + JUnit 5)**
   - Zero-recorded-session handling returning `0.0%` without division-by-zero errors.
   - Attendance percentage calculation with `LATE` treated consistently as attended.
   - Authorization rejection (`UnauthorizedOperationException`) when a faculty member opens another instructor's scheduled class.
   - Rejection of duplicate student entries in a single attendance submission.

4. **`UserServiceTest` (2 unit tests — Mockito + JUnit 5)**
   - Rejection of duplicate email addresses on user creation.
   - Rejection of duplicate institutional IDs on user creation.

5. **`SecurityAndWorkflowIntegrationTest` (7 integration tests — `@SpringBootTest` + `MockMvc` + H2)**
   - BCrypt form login redirect by role and CSRF-protected logout.
   - Role-based access control across `/admin/**`, `/faculty/**`, `/student/**`, `/reports`, and unauthenticated redirects.
   - Enforcement that faculty can open attendance only for their own assigned classes (HTTP 403 for other faculty classes).
   - Enforcement that students see only their own attendance records regardless of URL query parameters.
   - Database-backed timetable conflict detection and adjacent-slot persistence.
   - Attendance creation, idempotent session updates without duplicate rows, and database unique constraint enforcement (`DataIntegrityViolationException`).
   - Full rendering verification (HTTP 200 OK) of all login, Admin, Faculty, Student, Report, Print, and CSV export endpoints.
