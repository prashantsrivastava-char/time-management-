package com.edutime.config;

import com.edutime.entity.*;
import com.edutime.entity.enums.*;
import com.edutime.repository.*;
import com.edutime.service.AuditLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Development-only sample data seeder. Active ONLY under the 'dev' Spring profile
 * when app.demo.enabled=true. Never runs in production.
 */
@Component
@Profile("dev")
@Order(2)
public class DemoDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);
    private static final String DEMO_DEV_PASS = "DemoPass@2026";

    private final AppProperties appProperties;
    private final DepartmentRepository departmentRepository;
    private final ClassroomRepository classroomRepository;
    private final CohortRepository cohortRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final FacultyCourseAssignmentRepository facultyAssignmentRepository;
    private final StudentEnrollmentRepository studentEnrollmentRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final ClassSessionRepository classSessionRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AcademicActivityRepository academicActivityRepository;
    private final AuditLogService auditLogService;
    private final PasswordEncoder passwordEncoder;

    public DemoDataInitializer(AppProperties appProperties,
                               DepartmentRepository departmentRepository,
                               ClassroomRepository classroomRepository,
                               CohortRepository cohortRepository,
                               CourseRepository courseRepository,
                               UserRepository userRepository,
                               FacultyCourseAssignmentRepository facultyAssignmentRepository,
                               StudentEnrollmentRepository studentEnrollmentRepository,
                               TimetableEntryRepository timetableEntryRepository,
                               ClassSessionRepository classSessionRepository,
                               AttendanceRecordRepository attendanceRecordRepository,
                               AcademicActivityRepository academicActivityRepository,
                               AuditLogService auditLogService,
                               PasswordEncoder passwordEncoder) {
        this.appProperties = appProperties;
        this.departmentRepository = departmentRepository;
        this.classroomRepository = classroomRepository;
        this.cohortRepository = cohortRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.facultyAssignmentRepository = facultyAssignmentRepository;
        this.studentEnrollmentRepository = studentEnrollmentRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.classSessionRepository = classSessionRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.academicActivityRepository = academicActivityRepository;
        this.auditLogService = auditLogService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getDemo().isEnabled()) {
            return;
        }
        if (departmentRepository.count() > 0 || userRepository.count() > 1) {
            log.info("Development dataset already present; skipping demo seeding.");
            return;
        }

        // Departments
        Department cse = saveDept("CSE", "Computer Science & Engineering", "Software engineering, algorithms, databases, and AI systems.");
        Department ece = saveDept("ECE", "Electronics & Communication", "Embedded systems, VLSI, and communication networks.");
        Department math = saveDept("MATH", "Applied Mathematics", "Discrete mathematics, linear algebra, and probability.");

        // Classrooms
        Classroom lh101 = saveRoom("LH-101", "Academic Block A", 60, RoomType.LECTURE_HALL);
        Classroom lh102 = saveRoom("LH-102", "Academic Block A", 60, RoomType.LECTURE_HALL);
        Classroom lab201 = saveRoom("LAB-201", "Technology Center", 35, RoomType.LAB);
        Classroom sr301 = saveRoom("SR-301", "Academic Block B", 30, RoomType.SEMINAR_ROOM);

        // Cohorts
        Cohort cseY2A = saveCohort("CSE-Y2-A", "B.Tech CSE Year 2 - Section A", cse, "2026-2027 Odd");
        Cohort cseY3A = saveCohort("CSE-Y3-A", "B.Tech CSE Year 3 - Section A", cse, "2026-2027 Odd");
        Cohort eceY2A = saveCohort("ECE-Y2-A", "B.Tech ECE Year 2 - Section A", ece, "2026-2027 Odd");

        // Courses
        Course cs201 = saveCourse("CS201", "Data Structures & Algorithms", "Trees, graphs, hashing, and algorithm complexity.", 4, cse);
        Course cs202 = saveCourse("CS202", "Database Management Systems", "Relational modeling, SQL, transactions, and indexing.", 4, cse);
        Course cs305 = saveCourse("CS305", "Operating Systems", "Processes, scheduling, memory management, and concurrency.", 4, cse);
        Course ec204 = saveCourse("EC204", "Digital Signal Processing", "Discrete transforms, filtering, and signal analysis.", 3, ece);
        Course ma201 = saveCourse("MA201", "Probability & Statistics", "Distributions, hypothesis testing, and stochastic models.", 3, math);

        // Users (Create dev admin only if BootstrapInitializer didn't already create one)
        User admin = userRepository.findByEmailIgnoreCase("admin.demo@edutime.local")
                .orElseGet(() -> userRepository.existsByRole(Role.ADMIN)
                        ? userRepository.findByRoleAndActiveTrueOrderByFullNameAsc(Role.ADMIN).get(0)
                        : saveUser("ADM-DEMO-01", "Dr. Kavita Rao (Demo Admin)", "admin.demo@edutime.local",
                                Role.ADMIN, null, null, "Academic Registrar"));

        User fac1 = saveUser("FAC-101", "Dr. Priya Nair", "priya.nair@edutime.local", Role.FACULTY, cse, null, "Associate Professor");
        User fac2 = saveUser("FAC-102", "Prof. Arjun Mehta", "arjun.mehta@edutime.local", Role.FACULTY, cse, null, "Assistant Professor");
        User fac3 = saveUser("FAC-103", "Dr. Sneha Kulkarni", "sneha.kulkarni@edutime.local", Role.FACULTY, math, null, "Professor");

        User stu1 = saveUser("STU-2026-001", "Aarav Sharma", "aarav.sharma@edutime.local", Role.STUDENT, cse, cseY2A, "Undergraduate Student");
        User stu2 = saveUser("STU-2026-002", "Ananya Verma", "ananya.verma@edutime.local", Role.STUDENT, cse, cseY2A, "Undergraduate Student");
        User stu3 = saveUser("STU-2026-003", "Rohan Iyer", "rohan.iyer@edutime.local", Role.STUDENT, cse, cseY2A, "Undergraduate Student");
        User stu4 = saveUser("STU-2026-004", "Meera Krishnan", "meera.krishnan@edutime.local", Role.STUDENT, cse, cseY2A, "Undergraduate Student");
        User stu5 = saveUser("STU-2026-005", "Vikramaditya Das", "vikram.das@edutime.local", Role.STUDENT, cse, cseY3A, "Undergraduate Student");
        User stu6 = saveUser("STU-2026-006", "Nisha Patel", "nisha.patel@edutime.local", Role.STUDENT, ece, eceY2A, "Undergraduate Student");

        // Faculty Course Assignments
        assignFaculty(fac1, cs201);
        assignFaculty(fac1, cs305);
        assignFaculty(fac2, cs202);
        assignFaculty(fac3, ma201);
        assignFaculty(fac3, ec204);

        // Student Enrollments
        List<User> y2CseStudents = List.of(stu1, stu2, stu3, stu4);
        for (User s : y2CseStudents) {
            enrollStudent(s, cs201);
            enrollStudent(s, cs202);
            enrollStudent(s, ma201);
        }
        enrollStudent(stu5, cs305);
        enrollStudent(stu6, ec204);
        enrollStudent(stu6, ma201);

        // Conflict-free Timetable Entries across weekdays
        TimetableEntry ttMonCs201 = saveTimetable(cs201, fac1, lh101, cseY2A, DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 30), "Core DSA lecture");
        TimetableEntry ttMonCs202 = saveTimetable(cs202, fac2, lab201, cseY2A, DayOfWeek.MONDAY, LocalTime.of(10, 30), LocalTime.of(12, 0), "Adjacent DBMS lab");
        TimetableEntry ttTueMa201 = saveTimetable(ma201, fac3, lh102, cseY2A, DayOfWeek.TUESDAY, LocalTime.of(9, 30), LocalTime.of(11, 0), "Statistics lecture");
        TimetableEntry ttWedCs201 = saveTimetable(cs201, fac1, lh101, cseY2A, DayOfWeek.WEDNESDAY, LocalTime.of(9, 0), LocalTime.of(10, 30), "Graph algorithms");
        TimetableEntry ttThuCs202 = saveTimetable(cs202, fac2, lh101, cseY2A, DayOfWeek.THURSDAY, LocalTime.of(11, 0), LocalTime.of(12, 30), "Normalization & SQL");
        TimetableEntry ttFriMa201 = saveTimetable(ma201, fac3, sr301, cseY2A, DayOfWeek.FRIDAY, LocalTime.of(14, 0), LocalTime.of(15, 30), "Tutorial session");
        TimetableEntry ttTueCs305 = saveTimetable(cs305, fac1, lh101, cseY3A, DayOfWeek.TUESDAY, LocalTime.of(11, 15), LocalTime.of(12, 45), "CPU Scheduling");
        saveTimetable(ec204, fac3, lh102, eceY2A, DayOfWeek.WEDNESDAY, LocalTime.of(14, 0), LocalTime.of(15, 30), "Fourier Transform");

        // Sample Class Sessions & Attendance Records
        LocalDate today = LocalDate.now();
        LocalDate d1 = today.minusDays(7);
        LocalDate d2 = today.minusDays(5);
        LocalDate d3 = today.minusDays(2);

        ClassSession s1 = saveSession(ttMonCs201, d1, "Asymptotic Analysis & Recursion", fac1);
        markAttendance(s1, stu1, AttendanceStatus.PRESENT, fac1, null);
        markAttendance(s1, stu2, AttendanceStatus.PRESENT, fac1, null);
        markAttendance(s1, stu3, AttendanceStatus.ABSENT, fac1, "Medical leave");
        markAttendance(s1, stu4, AttendanceStatus.LATE, fac1, "Arrived 10 mins late");

        ClassSession s2 = saveSession(ttWedCs201, d2, "Binary Search Trees & AVL Rotations", fac1);
        markAttendance(s2, stu1, AttendanceStatus.PRESENT, fac1, null);
        markAttendance(s2, stu2, AttendanceStatus.ABSENT, fac1, null);
        markAttendance(s2, stu3, AttendanceStatus.ABSENT, fac1, null);
        markAttendance(s2, stu4, AttendanceStatus.PRESENT, fac1, null);

        ClassSession s3 = saveSession(ttMonCs202, d3, "Entity-Relationship Modeling Lab", fac2);
        markAttendance(s3, stu1, AttendanceStatus.PRESENT, fac2, null);
        markAttendance(s3, stu2, AttendanceStatus.LATE, fac2, null);
        markAttendance(s3, stu3, AttendanceStatus.ABSENT, fac2, null);
        markAttendance(s3, stu4, AttendanceStatus.PRESENT, fac2, null);

        ClassSession s4 = saveSession(ttTueMa201, today.minusDays(1), "Bayes Theorem Applications", fac3);
        markAttendance(s4, stu1, AttendanceStatus.PRESENT, fac3, null);
        markAttendance(s4, stu2, AttendanceStatus.PRESENT, fac3, null);
        markAttendance(s4, stu3, AttendanceStatus.PRESENT, fac3, null);
        markAttendance(s4, stu4, AttendanceStatus.ABSENT, fac3, null);

        ClassSession s5 = saveSession(ttTueCs305, today.minusDays(3), "Process States & Threading", fac1);
        markAttendance(s5, stu5, AttendanceStatus.PRESENT, fac1, null);

        // Academic Activities
        saveActivity("Mid-Semester Timetable Review & Feedback",
                "Faculty and department coordinators should submit room adjustment requests prior to mid-term week.",
                LocalDateTime.now().plusDays(3).withHour(10).withMinute(0),
                LocalDateTime.now().plusDays(3).withHour(12).withMinute(0),
                ActivityCategory.ACADEMIC, TargetAudience.FACULTY, ActivityStatus.PUBLISHED, null, admin);

        saveActivity("Data Structures Coding Lab Assessment",
                "Practical evaluation covering linked lists, stacks, trees, and graph traversal in LAB-201.",
                LocalDateTime.now().plusDays(5).withHour(14).withMinute(0),
                LocalDateTime.now().plusDays(5).withHour(16).withMinute(0),
                ActivityCategory.EXAM, TargetAudience.STUDENTS, ActivityStatus.PUBLISHED, cse, admin);

        saveActivity("Annual Academic Convocation & Seminar",
                "Institution-wide keynote on modern software architecture and research opportunities.",
                LocalDateTime.now().plusDays(10).withHour(11).withMinute(0),
                LocalDateTime.now().plusDays(10).withHour(13).withMinute(30),
                ActivityCategory.SEMINAR, TargetAudience.ALL, ActivityStatus.PUBLISHED, null, admin);

        auditLogService.record(admin.getEmail(), Role.ADMIN.name(), "SEED_DEMO_DATA", "System", null,
                "Seeded development-only sample academic dataset.");
        log.info("Development demo dataset seeded successfully.");
    }

    private Department saveDept(String code, String name, String desc) {
        Department d = new Department();
        d.setCode(code);
        d.setName(name);
        d.setDescription(desc);
        d.setActive(true);
        return departmentRepository.save(d);
    }

    private Classroom saveRoom(String code, String building, int capacity, RoomType type) {
        Classroom c = new Classroom();
        c.setRoomCode(code);
        c.setBuilding(building);
        c.setCapacity(capacity);
        c.setRoomType(type);
        c.setActive(true);
        return classroomRepository.save(c);
    }

    private Cohort saveCohort(String code, String name, Department dept, String term) {
        Cohort c = new Cohort();
        c.setCode(code);
        c.setName(name);
        c.setDepartment(dept);
        c.setAcademicTerm(term);
        c.setActive(true);
        return cohortRepository.save(c);
    }

    private Course saveCourse(String code, String name, String desc, int credits, Department dept) {
        Course c = new Course();
        c.setCode(code);
        c.setName(name);
        c.setDescription(desc);
        c.setCredits(credits);
        c.setDepartment(dept);
        c.setActive(true);
        return courseRepository.save(c);
    }

    private User saveUser(String instId, String name, String email, Role role,
                          Department dept, Cohort cohort, String designation) {
        User u = new User();
        u.setInstitutionalId(instId);
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(DEMO_DEV_PASS));
        u.setRole(role);
        u.setDepartment(dept);
        u.setCohort(cohort);
        u.setDesignation(designation);
        u.setActive(true);
        return userRepository.save(u);
    }

    private void assignFaculty(User faculty, Course course) {
        FacultyCourseAssignment a = new FacultyCourseAssignment();
        a.setFaculty(faculty);
        a.setCourse(course);
        a.setActive(true);
        facultyAssignmentRepository.save(a);
    }

    private void enrollStudent(User student, Course course) {
        StudentEnrollment e = new StudentEnrollment();
        e.setStudent(student);
        e.setCourse(course);
        e.setActive(true);
        studentEnrollmentRepository.save(e);
    }

    private TimetableEntry saveTimetable(Course course, User faculty, Classroom room, Cohort cohort,
                                         DayOfWeek day, LocalTime start, LocalTime end, String notes) {
        TimetableEntry tt = new TimetableEntry();
        tt.setCourse(course);
        tt.setFaculty(faculty);
        tt.setClassroom(room);
        tt.setCohort(cohort);
        tt.setDayOfWeek(day);
        tt.setStartTime(start);
        tt.setEndTime(end);
        tt.setStatus(TimetableStatus.ACTIVE);
        tt.setAcademicTerm(cohort.getAcademicTerm());
        tt.setNotes(notes);
        return timetableEntryRepository.save(tt);
    }

    private ClassSession saveSession(TimetableEntry tt, LocalDate date, String topic, User recorder) {
        ClassSession cs = new ClassSession();
        cs.setTimetableEntry(tt);
        cs.setSessionDate(date);
        cs.setTopic(topic);
        cs.setRecordedBy(recorder);
        return classSessionRepository.save(cs);
    }

    private void markAttendance(ClassSession session, User student, AttendanceStatus status, User marker, String remarks) {
        AttendanceRecord ar = new AttendanceRecord();
        ar.setClassSession(session);
        ar.setStudent(student);
        ar.setStatus(status);
        ar.setMarkedBy(marker);
        ar.setUpdatedBy(marker);
        ar.setRemarks(remarks);
        attendanceRecordRepository.save(ar);
    }

    private void saveActivity(String title, String desc, LocalDateTime start, LocalDateTime end,
                              ActivityCategory cat, TargetAudience aud, ActivityStatus status,
                              Department dept, User creator) {
        AcademicActivity a = new AcademicActivity();
        a.setTitle(title);
        a.setDescription(desc);
        a.setActivityDateTime(start);
        a.setEndDateTime(end);
        a.setCategory(cat);
        a.setTargetAudience(aud);
        a.setStatus(status);
        a.setDepartment(dept);
        a.setCreatedBy(creator);
        academicActivityRepository.save(a);
    }
}
