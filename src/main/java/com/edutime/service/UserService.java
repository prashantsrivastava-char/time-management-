package com.edutime.service;

import com.edutime.dto.UserFormDto;
import com.edutime.entity.Cohort;
import com.edutime.entity.Department;
import com.edutime.entity.User;
import com.edutime.entity.enums.Role;
import com.edutime.exception.BusinessValidationException;
import com.edutime.exception.ResourceNotFoundException;
import com.edutime.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final CohortRepository cohortRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final FacultyCourseAssignmentRepository facultyCourseAssignmentRepository;
    private final StudentEnrollmentRepository studentEnrollmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public UserService(UserRepository userRepository,
                       DepartmentRepository departmentRepository,
                       CohortRepository cohortRepository,
                       TimetableEntryRepository timetableEntryRepository,
                       AttendanceRecordRepository attendanceRecordRepository,
                       FacultyCourseAssignmentRepository facultyCourseAssignmentRepository,
                       StudentEnrollmentRepository studentEnrollmentRepository,
                       PasswordEncoder passwordEncoder,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.cohortRepository = cohortRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.facultyCourseAssignmentRepository = facultyCourseAssignmentRepository;
        this.studentEnrollmentRepository = studentEnrollmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public Page<User> searchUsers(String keyword, Role role, Long departmentId, Boolean active, Pageable pageable) {
        String normalized = keyword == null ? "" : keyword.trim();
        return userRepository.searchUsers(normalized, role, departmentId, active, pageable);
    }

    @Transactional(readOnly = true)
    public User getUserWithDetails(Long id) {
        return userRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<User> getActiveFaculty() {
        return userRepository.findByRoleAndActiveTrueOrderByFullNameAsc(Role.FACULTY);
    }

    @Transactional(readOnly = true)
    public List<User> getActiveStudents() {
        return userRepository.findByRoleAndActiveTrueOrderByFullNameAsc(Role.STUDENT);
    }

    @Transactional
    public User createUser(UserFormDto dto, String actorEmail, String actorRole) {
        String email = normalize(dto.getEmail()).toLowerCase();
        String institutionalId = normalize(dto.getInstitutionalId()).toUpperCase();

        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new BusinessValidationException("Password is required when creating a new account.");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessValidationException("Email address '" + email + "' is already registered.");
        }
        if (userRepository.existsByInstitutionalIdIgnoreCase(institutionalId)) {
            throw new BusinessValidationException("Institutional ID '" + institutionalId + "' already exists.");
        }

        User user = new User();
        applyFields(user, dto, email, institutionalId);
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));

        User saved = userRepository.save(user);
        auditLogService.record(actorEmail, actorRole, "CREATE_USER", "User", saved.getId(),
                "Created " + saved.getRole() + " account for " + saved.getFullName() + " (" + saved.getInstitutionalId() + ")");
        return saved;
    }

    @Transactional
    public User updateUser(Long id, UserFormDto dto, String actorEmail, String actorRole) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));

        String email = normalize(dto.getEmail()).toLowerCase();
        String institutionalId = normalize(dto.getInstitutionalId()).toUpperCase();

        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new BusinessValidationException("Email address '" + email + "' is already assigned to another user.");
        }
        if (userRepository.existsByInstitutionalIdIgnoreCaseAndIdNot(institutionalId, id)) {
            throw new BusinessValidationException("Institutional ID '" + institutionalId + "' is already assigned to another user.");
        }

        applyFields(user, dto, email, institutionalId);
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        }

        User saved = userRepository.save(user);
        auditLogService.record(actorEmail, actorRole, "UPDATE_USER", "User", saved.getId(),
                "Updated " + saved.getRole() + " account " + saved.getFullName() + " (" + saved.getInstitutionalId() + ")");
        return saved;
    }

    @Transactional
    public User toggleActiveStatus(Long id, Long currentActorId, String actorEmail, String actorRole) {
        if (id.equals(currentActorId)) {
            throw new BusinessValidationException("You cannot deactivate your own currently signed-in administrator account.");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));

        user.setActive(!user.isActive());
        User saved = userRepository.save(user);

        String action = saved.isActive() ? "ACTIVATE_USER" : "DEACTIVATE_USER";
        auditLogService.record(actorEmail, actorRole, action, "User", saved.getId(),
                (saved.isActive() ? "Activated" : "Deactivated") + " user " + saved.getFullName() + " (" + saved.getInstitutionalId() + ")");
        return saved;
    }

    @Transactional(readOnly = true)
    public boolean hasHistoricalReferences(Long userId) {
        return timetableEntryRepository.existsByFacultyId(userId)
                || attendanceRecordRepository.existsByStudentId(userId)
                || facultyCourseAssignmentRepository.existsByFacultyId(userId)
                || studentEnrollmentRepository.existsByStudentId(userId);
    }

    private void applyFields(User user, UserFormDto dto, String email, String institutionalId) {
        user.setInstitutionalId(institutionalId);
        user.setFullName(normalize(dto.getFullName()));
        user.setEmail(email);
        user.setRole(dto.getRole());
        user.setPhone(dto.getPhone() != null ? dto.getPhone().trim() : null);
        user.setDesignation(dto.getDesignation() != null ? dto.getDesignation().trim() : null);
        user.setActive(dto.isActive());

        if (dto.getDepartmentId() != null) {
            Department dept = departmentRepository.findById(dto.getDepartmentId())
                    .orElseThrow(() -> new BusinessValidationException("Selected department does not exist."));
            user.setDepartment(dept);
        } else {
            user.setDepartment(null);
        }

        if (dto.getRole() == Role.STUDENT && dto.getCohortId() != null) {
            Cohort cohort = cohortRepository.findById(dto.getCohortId())
                    .orElseThrow(() -> new BusinessValidationException("Selected student cohort does not exist."));
            user.setCohort(cohort);
        } else {
            user.setCohort(null);
        }
    }

    public UserFormDto toFormDto(User user) {
        UserFormDto dto = new UserFormDto();
        dto.setId(user.getId());
        dto.setInstitutionalId(user.getInstitutionalId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole());
        dto.setDepartmentId(user.getDepartment() != null ? user.getDepartment().getId() : null);
        dto.setCohortId(user.getCohort() != null ? user.getCohort().getId() : null);
        dto.setPhone(user.getPhone());
        dto.setDesignation(user.getDesignation());
        dto.setActive(user.isActive());
        return dto;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
