package com.edutime.servlet;

import com.edutime.entity.*;
import com.edutime.entity.enums.Role;
import com.edutime.entity.enums.RoomType;
import com.edutime.entity.enums.TimetableStatus;
import com.edutime.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end test against real embedded Tomcat verifying registered Jakarta HttpServlets
 * (/servlet/system-diagnostics and /servlet/timetable-feed) and Spring Security session auth.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class JakartaServletIntegrationTest {

    @LocalServerPort
    private int port;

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

    @BeforeEach
    void setup() {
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

        Classroom room = new Classroom();
        room.setRoomCode("LH-101");
        room.setBuilding("Main");
        room.setCapacity(60);
        room.setRoomType(RoomType.LECTURE_HALL);
        room = classroomRepository.save(room);

        Cohort cohort = new Cohort();
        cohort.setCode("CSE-Y2-A");
        cohort.setName("CSE Year 2 A");
        cohort.setDepartment(cse);
        cohort.setAcademicTerm("2026-2027");
        cohort = cohortRepository.save(cohort);

        Course course = new Course();
        course.setCode("CS201");
        course.setName("Data Structures");
        course.setCredits(4);
        course.setDepartment(cse);
        course = courseRepository.save(course);

        saveUser("ADM-1", "Admin", "admin.servlet@test.edu", Role.ADMIN, null, null);
        User fac = saveUser("FAC-1", "Dr. Priya", "fac.servlet@test.edu", Role.FACULTY, cse, null);
        User stu = saveUser("STU-1", "Aarav", "stu.servlet@test.edu", Role.STUDENT, cse, cohort);

        StudentEnrollment se = new StudentEnrollment();
        se.setStudent(stu);
        se.setCourse(course);
        enrollmentRepository.save(se);

        TimetableEntry tt = new TimetableEntry();
        tt.setCourse(course);
        tt.setFaculty(fac);
        tt.setClassroom(room);
        tt.setCohort(cohort);
        tt.setDayOfWeek(DayOfWeek.MONDAY);
        tt.setStartTime(LocalTime.of(9, 0));
        tt.setEndTime(LocalTime.of(10, 0));
        tt.setStatus(TimetableStatus.ACTIVE);
        timetableRepository.save(tt);
    }

    private User saveUser(String id, String name, String email, Role role, Department dept, Cohort cohort) {
        User u = new User();
        u.setInstitutionalId(id);
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("ServletPass@123"));
        u.setRole(role);
        u.setDepartment(dept);
        u.setCohort(cohort);
        u.setActive(true);
        return userRepository.save(u);
    }

    @Test
    void shouldServeAdminDiagnosticsServletAndStudentIcalFeedServletOverRealTomcat() throws Exception {
        // Admin session
        HttpClient adminClient = login("admin.servlet@test.edu", "ServletPass@123");
        HttpResponse<String> diagResp = adminClient.send(
                HttpRequest.newBuilder(URI.create(baseUrl() + "/servlet/system-diagnostics")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, diagResp.statusCode());
        assertTrue(diagResp.body().contains("\"servletName\": \"SystemDiagnosticsServlet\""));
        assertTrue(diagResp.body().contains("\"connectionValid\": true"));

        // Student session: blocked from diagnostics servlet (403), allowed on timetable feed servlet (.ics)
        HttpClient studentClient = login("stu.servlet@test.edu", "ServletPass@123");
        HttpResponse<String> forbiddenDiag = studentClient.send(
                HttpRequest.newBuilder(URI.create(baseUrl() + "/servlet/system-diagnostics")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(403, forbiddenDiag.statusCode());

        HttpResponse<String> icsResp = studentClient.send(
                HttpRequest.newBuilder(URI.create(baseUrl() + "/servlet/timetable-feed?format=ics")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, icsResp.statusCode());
        assertTrue(icsResp.body().contains("BEGIN:VCALENDAR"));
        assertTrue(icsResp.body().contains("CS201 - Data Structures"));
    }

    private HttpClient login(String email, String password) throws Exception {
        CookieManager cookies = new CookieManager();
        HttpClient client = HttpClient.newBuilder()
                .cookieHandler(cookies)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        HttpResponse<String> loginPage = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl() + "/login")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        Matcher m = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(loginPage.body());
        assertTrue(m.find(), "CSRF token should be present on login page");
        String csrf = m.group(1);

        String form = "email=" + enc(email) + "&password=" + enc(password) + "&_csrf=" + enc(csrf);
        HttpResponse<String> loginPost = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl() + "/login"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(form))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(302, loginPost.statusCode());
        return client;
    }

    private String baseUrl() {
        return "http://localhost:" + port;
    }

    private String enc(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }
}
