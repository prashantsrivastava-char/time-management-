package com.edutime.service;

import com.edutime.dto.ClassroomFormDto;
import com.edutime.dto.CohortFormDto;
import com.edutime.dto.CourseFormDto;
import com.edutime.dto.DepartmentFormDto;
import com.edutime.entity.*;
import com.edutime.entity.enums.Role;
import com.edutime.exception.BusinessValidationException;
import com.edutime.exception.ResourceNotFoundException;
import com.edutime.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AcademicStructureService {

    private final DepartmentRepository departmentRepository;
    private final CourseRepository courseRepository;
    private final ClassroomRepository classroomRepository;
    private final CohortRepository cohortRepository;
    private final UserRepository userRepository;
    private final FacultyCourseAssignmentRepository facultyAssignmentRepository;
    private final StudentEnrollmentRepository studentEnrollmentRepository;
    private final AuditLogService auditLogService;

    public AcademicStructureService(DepartmentRepository departmentRepository,
                                    CourseRepository courseRepository,
                                    ClassroomRepository classroomRepository,
                                    CohortRepository cohortRepository,
                                    UserRepository userRepository,
                                    FacultyCourseAssignmentRepository facultyAssignmentRepository,
                                    StudentEnrollmentRepository studentEnrollmentRepository,
                                    AuditLogService auditLogService) {
        this.departmentRepository = departmentRepository;
        this.courseRepository = courseRepository;
        this.classroomRepository = classroomRepository;
        this.cohortRepository = cohortRepository;
        this.userRepository = userRepository;
        this.facultyAssignmentRepository = facultyAssignmentRepository;
        this.studentEnrollmentRepository = studentEnrollmentRepository;
        this.auditLogService = auditLogService;
    }

    // --- Departments ---

    @Transactional(readOnly = true)
    public List<Department> getAllDepartments() {
        return departmentRepository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Department> getActiveDepartments() {
        return departmentRepository.findByActiveTrueOrderByNameAsc();
    }

    @Transactional
    public Department saveDepartment(DepartmentFormDto dto, String actorEmail, String actorRole) {
        String code = dto.getCode().trim().toUpperCase();
        String name = dto.getName().trim();

        Department department;
        boolean isNew = dto.getId() == null;
        if (isNew) {
            if (departmentRepository.existsByCodeIgnoreCase(code)) {
                throw new BusinessValidationException("Department code '" + code + "' already exists.");
            }
            if (departmentRepository.existsByNameIgnoreCase(name)) {
                throw new BusinessValidationException("Department name '" + name + "' already exists.");
            }
            department = new Department();
        } else {
            if (departmentRepository.existsByCodeIgnoreCaseAndIdNot(code, dto.getId())) {
                throw new BusinessValidationException("Department code '" + code + "' is already used.");
            }
            if (departmentRepository.existsByNameIgnoreCaseAndIdNot(name, dto.getId())) {
                throw new BusinessValidationException("Department name '" + name + "' is already used.");
            }
            department = departmentRepository.findById(dto.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        }

        department.setCode(code);
        department.setName(name);
        department.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);
        department.setActive(dto.isActive());

        Department saved = departmentRepository.save(department);
        auditLogService.record(actorEmail, actorRole, isNew ? "CREATE_DEPARTMENT" : "UPDATE_DEPARTMENT",
                "Department", saved.getId(), saved.getCode() + " - " + saved.getName());
        return saved;
    }

    // --- Courses ---

    @Transactional(readOnly = true)
    public List<Course> searchCourses(Long departmentId, String keyword) {
        return courseRepository.searchCourses(departmentId, keyword != null ? keyword.trim() : "");
    }

    @Transactional(readOnly = true)
    public List<Course> getActiveCourses() {
        return courseRepository.findByActiveTrueOrderByCodeAsc();
    }

    @Transactional
    public Course saveCourse(CourseFormDto dto, String actorEmail, String actorRole) {
        String code = dto.getCode().trim().toUpperCase();
        String name = dto.getName().trim();
        Department department = departmentRepository.findById(dto.getDepartmentId())
                .orElseThrow(() -> new BusinessValidationException("Selected department does not exist."));

        Course course;
        boolean isNew = dto.getId() == null;
        if (isNew) {
            if (courseRepository.existsByCodeIgnoreCase(code)) {
                throw new BusinessValidationException("Course code '" + code + "' already exists.");
            }
            course = new Course();
        } else {
            if (courseRepository.existsByCodeIgnoreCaseAndIdNot(code, dto.getId())) {
                throw new BusinessValidationException("Course code '" + code + "' is already used.");
            }
            course = courseRepository.findById(dto.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Course not found."));
        }

        course.setCode(code);
        course.setName(name);
        course.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);
        course.setCredits(dto.getCredits());
        course.setDepartment(department);
        course.setActive(dto.isActive());

        Course saved = courseRepository.save(course);
        auditLogService.record(actorEmail, actorRole, isNew ? "CREATE_COURSE" : "UPDATE_COURSE",
                "Course", saved.getId(), saved.getCode() + " - " + saved.getName());
        return saved;
    }

    // --- Classrooms ---

    @Transactional(readOnly = true)
    public List<Classroom> getAllClassrooms() {
        return classroomRepository.findAllByOrderByRoomCodeAsc();
    }

    @Transactional(readOnly = true)
    public List<Classroom> getActiveClassrooms() {
        return classroomRepository.findByActiveTrueOrderByRoomCodeAsc();
    }

    @Transactional
    public Classroom saveClassroom(ClassroomFormDto dto, String actorEmail, String actorRole) {
        String roomCode = dto.getRoomCode().trim().toUpperCase();
        Classroom classroom;
        boolean isNew = dto.getId() == null;
        if (isNew) {
            if (classroomRepository.existsByRoomCodeIgnoreCase(roomCode)) {
                throw new BusinessValidationException("Classroom code '" + roomCode + "' already exists.");
            }
            classroom = new Classroom();
        } else {
            if (classroomRepository.existsByRoomCodeIgnoreCaseAndIdNot(roomCode, dto.getId())) {
                throw new BusinessValidationException("Classroom code '" + roomCode + "' is already used.");
            }
            classroom = classroomRepository.findById(dto.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Classroom not found."));
        }

        classroom.setRoomCode(roomCode);
        classroom.setBuilding(dto.getBuilding().trim());
        classroom.setCapacity(dto.getCapacity());
        classroom.setRoomType(dto.getRoomType());
        classroom.setActive(dto.isActive());

        Classroom saved = classroomRepository.save(classroom);
        auditLogService.record(actorEmail, actorRole, isNew ? "CREATE_CLASSROOM" : "UPDATE_CLASSROOM",
                "Classroom", saved.getId(), saved.getRoomCode() + " (" + saved.getBuilding() + ")");
        return saved;
    }

    // --- Cohorts ---

    @Transactional(readOnly = true)
    public List<Cohort> getAllCohorts() {
        return cohortRepository.findAllByOrderByCodeAsc();
    }

    @Transactional(readOnly = true)
    public List<Cohort> getActiveCohorts() {
        return cohortRepository.findByActiveTrueOrderByCodeAsc();
    }

    @Transactional
    public Cohort saveCohort(CohortFormDto dto, String actorEmail, String actorRole) {
        String code = dto.getCode().trim().toUpperCase();
        Department department = departmentRepository.findById(dto.getDepartmentId())
                .orElseThrow(() -> new BusinessValidationException("Selected department does not exist."));

        Cohort cohort;
        boolean isNew = dto.getId() == null;
        if (isNew) {
            if (cohortRepository.existsByCodeIgnoreCase(code)) {
                throw new BusinessValidationException("Cohort code '" + code + "' already exists.");
            }
            cohort = new Cohort();
        } else {
            if (cohortRepository.existsByCodeIgnoreCaseAndIdNot(code, dto.getId())) {
                throw new BusinessValidationException("Cohort code '" + code + "' is already used.");
            }
            cohort = cohortRepository.findById(dto.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Cohort not found."));
        }

        cohort.setCode(code);
        cohort.setName(dto.getName().trim());
        cohort.setDepartment(department);
        cohort.setAcademicTerm(dto.getAcademicTerm().trim());
        cohort.setActive(dto.isActive());

        Cohort saved = cohortRepository.save(cohort);
        auditLogService.record(actorEmail, actorRole, isNew ? "CREATE_COHORT" : "UPDATE_COHORT",
                "Cohort", saved.getId(), saved.getCode() + " - " + saved.getName());
        return saved;
    }

    // --- Faculty-Course Assignments ---

    @Transactional(readOnly = true)
    public List<FacultyCourseAssignment> getAllFacultyAssignments() {
        return facultyAssignmentRepository.findAllByOrderByAssignedAtDesc();
    }

    @Transactional
    public FacultyCourseAssignment assignFacultyToCourse(Long facultyId, Long courseId, String actorEmail, String actorRole) {
        User faculty = userRepository.findById(facultyId)
                .orElseThrow(() -> new BusinessValidationException("Selected faculty user does not exist."));
        if (faculty.getRole() != Role.FACULTY) {
            throw new BusinessValidationException("Only users with the FACULTY role can be assigned to teach courses.");
        }
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new BusinessValidationException("Selected course does not exist."));

        FacultyCourseAssignment assignment = facultyAssignmentRepository.findByFacultyIdAndCourseId(facultyId, courseId)
                .orElseGet(FacultyCourseAssignment::new);

        if (assignment.getId() != null && assignment.isActive()) {
            throw new BusinessValidationException(faculty.getFullName() + " is already assigned to " + course.getCode() + ".");
        }

        assignment.setFaculty(faculty);
        assignment.setCourse(course);
        assignment.setActive(true);

        FacultyCourseAssignment saved = facultyAssignmentRepository.save(assignment);
        auditLogService.record(actorEmail, actorRole, "ASSIGN_FACULTY_COURSE", "FacultyCourseAssignment", saved.getId(),
                "Assigned " + faculty.getFullName() + " to " + course.getCode());
        return saved;
    }

    @Transactional
    public void toggleFacultyAssignment(Long assignmentId, String actorEmail, String actorRole) {
        FacultyCourseAssignment assignment = facultyAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found."));
        assignment.setActive(!assignment.isActive());
        facultyAssignmentRepository.save(assignment);
        auditLogService.record(actorEmail, actorRole, "TOGGLE_FACULTY_COURSE", "FacultyCourseAssignment", assignment.getId(),
                (assignment.isActive() ? "Activated" : "Deactivated") + " faculty course assignment");
    }

    // --- Student Enrollments ---

    @Transactional(readOnly = true)
    public List<StudentEnrollment> getAllStudentEnrollments() {
        return studentEnrollmentRepository.findAllByOrderByEnrolledAtDesc();
    }

    @Transactional
    public StudentEnrollment enrollStudentInCourse(Long studentId, Long courseId, String actorEmail, String actorRole) {
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new BusinessValidationException("Selected student does not exist."));
        if (student.getRole() != Role.STUDENT) {
            throw new BusinessValidationException("Only users with the STUDENT role can be enrolled in courses.");
        }
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new BusinessValidationException("Selected course does not exist."));

        StudentEnrollment enrollment = studentEnrollmentRepository.findByStudentIdAndCourseId(studentId, courseId)
                .orElseGet(StudentEnrollment::new);

        if (enrollment.getId() != null && enrollment.isActive()) {
            throw new BusinessValidationException(student.getFullName() + " is already enrolled in " + course.getCode() + ".");
        }

        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setActive(true);

        StudentEnrollment saved = studentEnrollmentRepository.save(enrollment);
        auditLogService.record(actorEmail, actorRole, "ENROLL_STUDENT", "StudentEnrollment", saved.getId(),
                "Enrolled " + student.getFullName() + " (" + student.getInstitutionalId() + ") in " + course.getCode());
        return saved;
    }

    @Transactional
    public void toggleStudentEnrollment(Long enrollmentId, String actorEmail, String actorRole) {
        StudentEnrollment enrollment = studentEnrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found."));
        enrollment.setActive(!enrollment.isActive());
        studentEnrollmentRepository.save(enrollment);
        auditLogService.record(actorEmail, actorRole, "TOGGLE_STUDENT_ENROLLMENT", "StudentEnrollment", enrollment.getId(),
                (enrollment.isActive() ? "Activated" : "Deactivated") + " student enrollment");
    }
}
