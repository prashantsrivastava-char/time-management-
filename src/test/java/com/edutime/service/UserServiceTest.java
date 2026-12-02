package com.edutime.service;

import com.edutime.dto.UserFormDto;
import com.edutime.entity.enums.Role;
import com.edutime.exception.BusinessValidationException;
import com.edutime.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private CohortRepository cohortRepository;
    @Mock private TimetableEntryRepository timetableEntryRepository;
    @Mock private AttendanceRecordRepository attendanceRecordRepository;
    @Mock private FacultyCourseAssignmentRepository facultyCourseAssignmentRepository;
    @Mock private StudentEnrollmentRepository studentEnrollmentRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditLogService auditLogService;

    @InjectMocks
    private UserService userService;

    @Test
    void shouldRejectDuplicateEmailOnCreate() {
        UserFormDto dto = new UserFormDto();
        dto.setInstitutionalId("STU-999");
        dto.setFullName("Test Student");
        dto.setEmail("duplicate@edutime.local");
        dto.setPassword("StrongPass123!");
        dto.setRole(Role.STUDENT);

        when(userRepository.existsByEmailIgnoreCase("duplicate@edutime.local")).thenReturn(true);

        assertThrows(BusinessValidationException.class,
                () -> userService.createUser(dto, "admin@edutime.local", "ADMIN"));
    }

    @Test
    void shouldRejectDuplicateInstitutionalIdOnCreate() {
        UserFormDto dto = new UserFormDto();
        dto.setInstitutionalId("FAC-101");
        dto.setFullName("Test Faculty");
        dto.setEmail("unique@edutime.local");
        dto.setPassword("StrongPass123!");
        dto.setRole(Role.FACULTY);

        when(userRepository.existsByEmailIgnoreCase("unique@edutime.local")).thenReturn(false);
        when(userRepository.existsByInstitutionalIdIgnoreCase("FAC-101")).thenReturn(true);

        assertThrows(BusinessValidationException.class,
                () -> userService.createUser(dto, "admin@edutime.local", "ADMIN"));
    }
}
