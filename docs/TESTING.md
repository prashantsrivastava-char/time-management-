# Automated Testing Guide

## Test Isolation
All automated tests execute under the `test` Spring profile (`src/test/resources/application-test.properties`) using an isolated in-memory H2 database configured with `MODE=MySQL`. Tests never touch a local or production MySQL database.

## Running the Test Suite

```powershell
.\mvnw.cmd test
```

## Verified Test Results (Executed via `.\mvnw.cmd clean package -o -B`)
- **Total Tests Executed:** 28
- **Failures:** 0
- **Errors:** 0
- **Skipped:** 0

### Test Suites Covered

1. **`TimetableServiceTest` (6 unit tests — Mockito + JUnit 5)**
   - Valid non-overlapping timetable creation.
   - Rejection of invalid time ranges (`start == end` and `start > end`).
   - Faculty, classroom, and student cohort scheduling conflict detection (`existing.start < new.end AND existing.end > new.start`).
   - Allowance of adjacent non-overlapping class periods.

2. **`FacultyWorkloadServiceTest` (2 unit tests — Mockito + JUnit 5)**
   - Interval merging across overlapping timetable slots to prevent double-counting.
   - Weekly teaching hours calculation and formatting.

3. **`AttendanceServiceTest` (4 unit tests — Mockito + JUnit 5)**
   - Zero-recorded-session handling returning `0.0%` without division-by-zero errors.
   - Attendance percentage calculation with `LATE` treated consistently as attended.
   - Authorization rejection (`UnauthorizedOperationException`) when faculty accesses another instructor's class.
   - Rejection of duplicate student entries in a single attendance submission.

4. **`UserServiceTest` (2 unit tests — Mockito + JUnit 5)**
   - Rejection of duplicate email addresses and duplicate institutional IDs on user creation.

5. **`GenericsAndExportersTest` (3 unit tests — JUnit 5)**
   - OOP inheritance and polymorphism (`BaseAuditableEntity.getSummaryLabel()`, `SchedulableResource`).
   - Generics & Collections (`GroupedScheduleIndex<K, V>`, `CollectionStatsUtils`).
   - Polymorphic `ReportExporter` implementations (`CsvAttendanceExporter`, `JsonAttendanceExporter`, `IcalTimetableExporter`).

6. **`SchedulingLockManagerTest` (2 concurrency unit tests — JUnit 5)**
   - 8 concurrent worker threads competing on `SchedulingLockManager.executeWithDayLock(...)` using `CountDownLatch`, verifying serialized critical-section execution.
   - `AsyncTelemetryAndTaskService` `ExecutorService` + `CompletableFuture` execution and synchronized event buffer.

7. **`SecurityAndWorkflowIntegrationTest` (8 integration tests — `@SpringBootTest` + `MockMvc` + H2)**
   - BCrypt form login redirect by role and CSRF-protected logout.
   - Role-based access control across `/admin/**`, `/faculty/**`, `/student/**`, `/reports/**`, and unauthenticated redirects.
   - Faculty class ownership enforcement and student attendance isolation.
   - Database-backed timetable conflict detection, adjacent slots, and attendance unique constraints.
   - Pure JDBC DAO verification (`JdbcConnectionProvider`, `JdbcAnalyticsDao`, `JdbcAuditDao` explicit `commit`/`rollback`).
   - Live conflict preview endpoint (`POST /admin/timetable/check-conflict`), JSON/CSV attendance exports, Admin Diagnostics UI, and full Thymeleaf view rendering.

8. **`JakartaServletIntegrationTest` (1 end-to-end embedded Tomcat test — `@SpringBootTest(RANDOM_PORT)`)**
   - Full HTTP session login with CSRF against embedded Tomcat.
   - Verification of registered Jakarta `HttpServlet` endpoints: `SystemDiagnosticsServlet` (`/servlet/system-diagnostics`, Admin-only) and `TimetableFeedServlet` (`/servlet/timetable-feed?format=ics`, student iCalendar feed).
