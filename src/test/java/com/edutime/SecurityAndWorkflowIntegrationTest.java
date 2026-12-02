package com.edutime;

import com.edutime.dto.AttendanceSubmissionDto;
import com.edutime.dto.TimetableEntryFormDto;
import com.edutime.entity.*;
import com.edutime.entity.enums.AttendanceStatus;
import com.edutime.entity.enums.Role;
import com.edutime.entity.enums.RoomType;
import com.edutime.exception.SchedulingConflictException;
import com.edutime.jdbc.JdbcAnalyticsDao;
import com.edutime.jdbc.JdbcAuditDao;
import com.edutime.jdbc.JdbcConnectionProvider;
import com.edutime.repository.*;
import com.edutime.security.CustomUserDetails;
import com.edutime.service.AttendanceService;
import com.edutime.service.TimetableService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndWorkflowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ClassroomRepository classroomRepository;
    @Autowired private CohortRepository cohortRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentEnrollmentRepository enrollmentRepository;
    @Autowired private TimetableEntryRepository timetableRepository;
    @Autowired private ClassSessionRepository classSessionRepository;
    @Autowired private AttendanceRecordRepository attendanceRecordRepository;
    @Autowired private AuditLogRepository auditLogRepository;

    @Autowired private TimetableService timetableService;
    @Autowired private AttendanceService attendanceService;
    @Autowired private JdbcConnectionProvider jdbcConnectionProvider;
    @Autowired private JdbcAnalyticsDao jdbcAnalyticsDao;
    @Autowired private JdbcAuditDao jdbcAuditDao;

    private User adminUser;
    private User faculty1;
    private User faculty2;
    private User student1;
    private User student2;
    private Course course1;
    private Classroom room1;
    private Classroom room2;
    private Cohort cohort1;
    private Cohort cohort2;
    private TimetableEntry faculty1Entry;
    private TimetableEntry faculty2Entry;

    @BeforeEach
    void initTestData() {
        attendanceRecordRepository.deleteAll();
        classSessionRepository.deleteAll();
        timetableRepository.deleteAll();
        enrollmentRepository.deleteAll();
        courseRepository.deleteAll();
        auditLogRepository.deleteAll();
        userRepository.deleteAll();
        cohortRepository.deleteAll();
        classroomRepository.deleteAll();
        departmentRepository.deleteAll();

        Department cse = new Department();
        cse.setCode("CSE");
        cse.setName("Computer Science");
        cse = departmentRepository.save(cse);

        room1 = new Classroom();
        room1.setRoomCode("LH-101");
        room1.setBuilding("Main");
        room1.setCapacity(60);
        room1.setRoomType(RoomType.LECTURE_HALL);
        room1 = classroomRepository.save(room1);

        room2 = new Classroom();
        room2.setRoomCode("LH-102");
        room2.setBuilding("Main");
        room2.setCapacity(60);
        room2.setRoomType(RoomType.LECTURE_HALL);
        room2 = classroomRepository.save(room2);

        cohort1 = new Cohort();
        cohort1.setCode("CSE-Y2-A");
        cohort1.setName("CSE Year 2 A");
        cohort1.setDepartment(cse);
        cohort1.setAcademicTerm("2026-2027");
        cohort1 = cohortRepository.save(cohort1);

        cohort2 = new Cohort();
        cohort2.setCode("CSE-Y2-B");
        cohort2.setName("CSE Year 2 B");
        cohort2.setDepartment(cse);
        cohort2.setAcademicTerm("2026-2027");
        cohort2 = cohortRepository.save(cohort2);

        course1 = new Course();
        course1.setCode("CS201");
        course1.setName("Data Structures");
        course1.setCredits(4);
        course1.setDepartment(cse);
        course1 = courseRepository.save(course1);

        adminUser = createUser("ADM-001", "Admin User", "admin@test.edu", Role.ADMIN, null, null);
        faculty1 = createUser("FAC-001", "Dr. One", "fac1@test.edu", Role.FACULTY, cse, null);
        faculty2 = createUser("FAC-002", "Dr. Two", "fac2@test.edu", Role.FACULTY, cse, null);
        student1 = createUser("STU-001", "Alice Student", "stu1@test.edu", Role.STUDENT, cse, cohort1);
        student2 = createUser("STU-002", "Bob Student", "stu2@test.edu", Role.STUDENT, cse, cohort2);

        StudentEnrollment se1 = new StudentEnrollment();
        se1.setStudent(student1);
        se1.setCourse(course1);
        enrollmentRepository.save(se1);

        StudentEnrollment se2 = new StudentEnrollment();
        se2.setStudent(student2);
        se2.setCourse(course1);
        enrollmentRepository.save(se2);

        TimetableEntryFormDto dto1 = new TimetableEntryFormDto();
        dto1.setCourseId(course1.getId());
        dto1.setFacultyId(faculty1.getId());
        dto1.setClassroomId(room1.getId());
        dto1.setCohortId(cohort1.getId());
        dto1.setDayOfWeek(DayOfWeek.MONDAY);
        dto1.setStartTime(LocalTime.of(9, 0));
        dto1.setEndTime(LocalTime.of(10, 0));
        faculty1Entry = timetableService.saveTimetableEntry(dto1, adminUser.getEmail(), "ADMIN");

        TimetableEntryFormDto dto2 = new TimetableEntryFormDto();
        dto2.setCourseId(course1.getId());
        dto2.setFacultyId(faculty2.getId());
        dto2.setClassroomId(room2.getId());
        dto2.setCohortId(cohort2.getId());
        dto2.setDayOfWeek(DayOfWeek.TUESDAY);
        dto2.setStartTime(LocalTime.of(9, 0));
        dto2.setEndTime(LocalTime.of(10, 0));
        faculty2Entry = timetableService.saveTimetableEntry(dto2, adminUser.getEmail(), "ADMIN");
    }

    private User createUser(String id, String name, String email, Role role, Department dept, Cohort cohort) {
        User u = new User();
        u.setInstitutionalId(id);
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("TestPass@123"));
        u.setRole(role);
        u.setDepartment(dept);
        u.setCohort(cohort);
        u.setActive(true);
        return userRepository.save(u);
    }

    @Test
    void shouldAuthenticateLoginAndLogoutSuccessfully() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "admin@test.edu")
                        .param("password", "TestPass@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        mockMvc.perform(post("/logout")
                        .with(user(new CustomUserDetails(adminUser)))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout=true"));
    }

    @Test
    void shouldEnforceRoleBasedAccessControl() throws Exception {
        // Unauthenticated redirected to login
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        // Student blocked from Admin & Faculty & Reports
        mockMvc.perform(get("/admin/users").with(user(new CustomUserDetails(student1))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/faculty/dashboard").with(user(new CustomUserDetails(student1))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/reports").with(user(new CustomUserDetails(student1))))
                .andExpect(status().isForbidden());

        // Faculty blocked from Admin & Student
        mockMvc.perform(get("/admin/dashboard").with(user(new CustomUserDetails(faculty1))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/student/dashboard").with(user(new CustomUserDetails(faculty1))))
                .andExpect(status().isForbidden());

        // Admin allowed on /admin/dashboard
        mockMvc.perform(get("/admin/dashboard").with(user(new CustomUserDetails(adminUser))))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRestrictFacultyToAssignedClassesOnly() throws Exception {
        // Faculty 1 opening own class -> 200 OK
        mockMvc.perform(get("/faculty/attendance/mark")
                        .param("timetableEntryId", faculty1Entry.getId().toString())
                        .with(user(new CustomUserDetails(faculty1))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Alice Student")));

        // Faculty 1 attempting to open Faculty 2's class -> 403 Forbidden
        mockMvc.perform(get("/faculty/attendance/mark")
                        .param("timetableEntryId", faculty2Entry.getId().toString())
                        .with(user(new CustomUserDetails(faculty1))))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldIsolateStudentAttendanceToAuthenticatedStudentOnly() throws Exception {
        AttendanceSubmissionDto sub = new AttendanceSubmissionDto();
        sub.setTimetableEntryId(faculty2Entry.getId());
        sub.setSessionDate(LocalDate.now());
        sub.setTopic("Secret Topic For Bob");
        AttendanceSubmissionDto.StudentAttendanceEntry bobEntry = new AttendanceSubmissionDto.StudentAttendanceEntry();
        bobEntry.setStudentId(student2.getId());
        bobEntry.setStatus(AttendanceStatus.ABSENT);
        bobEntry.setRemarks("Bob Private Remark");
        sub.setEntries(List.of(bobEntry));
        attendanceService.saveAttendance(sub, faculty2.getId(), faculty2.getEmail(), "FACULTY");

        // Student 1 tries passing studentId=student2.id; controller ignores param and only returns Alice's records
        mockMvc.perform(get("/student/attendance")
                        .param("studentId", student2.getId().toString())
                        .with(user(new CustomUserDetails(student1))))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Bob Private Remark"))))
                .andExpect(content().string(not(containsString("Secret Topic For Bob"))));
    }

    @Test
    void shouldPreventOverlappingTimetableEntriesInDatabase() {
        // Overlapping faculty, classroom, and cohort
        TimetableEntryFormDto conflict = new TimetableEntryFormDto();
        conflict.setCourseId(course1.getId());
        conflict.setFacultyId(faculty1.getId());
        conflict.setClassroomId(room2.getId());
        conflict.setCohortId(cohort2.getId());
        conflict.setDayOfWeek(DayOfWeek.MONDAY);
        conflict.setStartTime(LocalTime.of(9, 30));
        conflict.setEndTime(LocalTime.of(10, 30));

        assertThrows(SchedulingConflictException.class,
                () -> timetableService.saveTimetableEntry(conflict, adminUser.getEmail(), "ADMIN"));

        // Adjacent non-overlapping slot succeeds
        TimetableEntryFormDto adjacent = new TimetableEntryFormDto();
        adjacent.setCourseId(course1.getId());
        adjacent.setFacultyId(faculty1.getId());
        adjacent.setClassroomId(room1.getId());
        adjacent.setCohortId(cohort1.getId());
        adjacent.setDayOfWeek(DayOfWeek.MONDAY);
        adjacent.setStartTime(LocalTime.of(10, 0));
        adjacent.setEndTime(LocalTime.of(11, 0));

        TimetableEntry saved = timetableService.saveTimetableEntry(adjacent, adminUser.getEmail(), "ADMIN");
        assertNotNull(saved.getId());
    }

    @Test
    void shouldUpdateAttendanceWithoutCreatingDuplicatesAndEnforceDbConstraints() {
        LocalDate date = LocalDate.now();
        AttendanceSubmissionDto sub = new AttendanceSubmissionDto();
        sub.setTimetableEntryId(faculty1Entry.getId());
        sub.setSessionDate(date);
        sub.setTopic("Trees");

        AttendanceSubmissionDto.StudentAttendanceEntry e = new AttendanceSubmissionDto.StudentAttendanceEntry();
        e.setStudentId(student1.getId());
        e.setStatus(AttendanceStatus.PRESENT);
        sub.setEntries(List.of(e));

        ClassSession session = attendanceService.saveAttendance(sub, faculty1.getId(), faculty1.getEmail(), "FACULTY");
        assertEquals(1, attendanceRecordRepository.findByClassSessionIdOrderByStudentFullNameAsc(session.getId()).size());

        // Update same session -> updates existing row, does not duplicate
        e.setStatus(AttendanceStatus.LATE);
        e.setRemarks("Traffic delay");
        attendanceService.saveAttendance(sub, faculty1.getId(), faculty1.getEmail(), "FACULTY");

        List<AttendanceRecord> records = attendanceRecordRepository.findByClassSessionIdOrderByStudentFullNameAsc(session.getId());
        assertEquals(1, records.size());
        assertEquals(AttendanceStatus.LATE, records.get(0).getStatus());

        // Database unique constraint prevents direct duplicate insert
        AttendanceRecord duplicate = new AttendanceRecord();
        duplicate.setClassSession(session);
        duplicate.setStudent(student1);
        duplicate.setStatus(AttendanceStatus.ABSENT);
        duplicate.setMarkedBy(faculty1);
        duplicate.setUpdatedBy(faculty1);
        assertThrows(DataIntegrityViolationException.class, () -> attendanceRecordRepository.saveAndFlush(duplicate));
    }

    @Test
    void shouldRenderAllRoleDashboardsViewsAndCsvExportWithoutTemplateErrors() throws Exception {
        // Public login page
        mockMvc.perform(get("/login")).andExpect(status().isOk());

        // Admin views
        CustomUserDetails adminDetails = new CustomUserDetails(adminUser);
        for (String path : List.of(
                "/admin/dashboard", "/admin/users", "/admin/users/new",
                "/admin/departments", "/admin/courses", "/admin/classrooms",
                "/admin/assignments", "/admin/timetable", "/admin/timetable/new",
                "/admin/workload", "/admin/activities", "/admin/activities/new",
                "/reports", "/reports/print")) {
            mockMvc.perform(get(path).with(user(adminDetails)))
                    .andExpect(status().isOk());
        }

        // Faculty views
        CustomUserDetails facultyDetails = new CustomUserDetails(faculty1);
        for (String path : List.of(
                "/faculty/dashboard", "/faculty/timetable", "/faculty/attendance",
                "/faculty/workload", "/faculty/activities", "/reports")) {
            mockMvc.perform(get(path).with(user(facultyDetails)))
                    .andExpect(status().isOk());
        }

        // Student views
        CustomUserDetails studentDetails = new CustomUserDetails(student1);
        for (String path : List.of(
                "/student/dashboard", "/student/timetable",
                "/student/attendance", "/student/activities")) {
            mockMvc.perform(get(path).with(user(studentDetails)))
                    .andExpect(status().isOk());
        }

        // CSV Export
        mockMvc.perform(get("/reports/export/attendance.csv").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attendance-report.csv")));

        // JSON Export (polymorphic ReportExporter)
        mockMvc.perform(get("/reports/export/attendance").param("format", "json").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attendance-report.json")));

        // Admin Diagnostics UI & Async Task
        mockMvc.perform(get("/admin/diagnostics").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("JDBC Connection Metadata")));

        mockMvc.perform(post("/admin/diagnostics/run-async-task").with(user(adminDetails)).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/diagnostics"));
    }

    @Test
    void shouldVerifyJdbcDaosJakartaServletsAndConflictPreview() throws Exception {
        // Pure JDBC metadata & analytics DAOs
        assertEquals("true", jdbcConnectionProvider.getDatabaseMetadataSummary().get("connectionValid"));
        assertFalse(jdbcAnalyticsDao.fetchDepartmentAnalytics().isEmpty());
        assertFalse(jdbcAnalyticsDao.fetchClassroomUtilization().isEmpty());
        assertTrue(jdbcAnalyticsDao.fetchTableRowCounts().get("users") >= 5L);

        long beforeAuditCount = auditLogRepository.count();
        jdbcAuditDao.insertAuditRecordWithExplicitTx(
                "admin@test.edu", "ADMIN", "JDBC_TEST", "System", null, "Explicit JDBC tx test");
        assertEquals(beforeAuditCount + 1, auditLogRepository.count());

        // Live conflict preview endpoint
        CustomUserDetails adminDetails = new CustomUserDetails(adminUser);
        mockMvc.perform(post("/admin/timetable/check-conflict")
                        .with(user(adminDetails))
                        .with(csrf())
                        .param("facultyId", faculty1.getId().toString())
                        .param("classroomId", room2.getId().toString())
                        .param("cohortId", cohort2.getId().toString())
                        .param("dayOfWeek", "MONDAY")
                        .param("startTime", "09:30")
                        .param("endTime", "10:30"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"valid\":false")));
    }
}
