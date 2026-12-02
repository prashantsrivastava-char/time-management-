package com.edutime.service;

import com.edutime.config.AppProperties;
import com.edutime.dto.AttendanceSubmissionDto;
import com.edutime.dto.CourseAttendanceSummaryDto;
import com.edutime.entity.*;
import com.edutime.entity.enums.AttendanceStatus;
import com.edutime.entity.enums.Role;
import com.edutime.exception.BusinessValidationException;
import com.edutime.exception.UnauthorizedOperationException;
import com.edutime.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock private TimetableEntryRepository timetableEntryRepository;
    @Mock private ClassSessionRepository classSessionRepository;
    @Mock private AttendanceRecordRepository attendanceRecordRepository;
    @Mock private StudentEnrollmentRepository studentEnrollmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditLogService auditLogService;

    private AppProperties appProperties;
    private AttendanceService attendanceService;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getAttendance().setMinimumPercentage(75.0);
        appProperties.getAttendance().setCountLateAsPresent(true);
        attendanceService = new AttendanceService(
                timetableEntryRepository, classSessionRepository, attendanceRecordRepository,
                studentEnrollmentRepository, userRepository, appProperties, auditLogService
        );
    }

    @Test
    void shouldHandleZeroRecordedSessionsWithoutDivisionByZero() {
        Course course = new Course();
        course.setId(1L);
        course.setCode("CS201");
        course.setName("Data Structures");

        CourseAttendanceSummaryDto summary = attendanceService.buildCourseSummary(course, List.of());
        assertEquals(0L, summary.getTotalRecordedSessions());
        assertEquals(0.0, summary.getAttendancePercentage());
        assertFalse(summary.isBelowThreshold());
    }

    @Test
    void shouldCalculateAttendancePercentageConsistentlyWithLateAsAttended() {
        Course course = new Course();
        course.setId(1L);
        course.setCode("CS201");
        course.setName("Data Structures");

        AttendanceRecord p = record(AttendanceStatus.PRESENT);
        AttendanceRecord l = record(AttendanceStatus.LATE);
        AttendanceRecord a = record(AttendanceStatus.ABSENT);

        CourseAttendanceSummaryDto summary = attendanceService.buildCourseSummary(course, List.of(p, l, a));
        // 2 attended (1 PRESENT + 1 LATE) out of 3 = 66.67% (< 75%)
        assertEquals(3L, summary.getTotalRecordedSessions());
        assertEquals(2L, summary.getAttendedSessions());
        assertEquals(66.67, summary.getAttendancePercentage());
        assertTrue(summary.isBelowThreshold());
    }

    @Test
    void shouldRejectFacultyAccessingAnotherInstructorsClass() {
        User otherFaculty = new User();
        otherFaculty.setId(99L);

        TimetableEntry entry = new TimetableEntry();
        entry.setId(10L);
        entry.setFaculty(otherFaculty);

        when(timetableEntryRepository.findWithDetailsById(10L)).thenReturn(Optional.of(entry));

        assertThrows(UnauthorizedOperationException.class,
                () -> attendanceService.getAuthorizedTimetableEntry(10L, 1L));
    }

    @Test
    void shouldRejectDuplicateStudentEntriesInSubmission() {
        User faculty = new User();
        faculty.setId(1L);
        faculty.setRole(Role.FACULTY);

        Course course = new Course();
        course.setId(5L);
        course.setCode("CS201");

        TimetableEntry entry = new TimetableEntry();
        entry.setId(10L);
        entry.setFaculty(faculty);
        entry.setCourse(course);

        when(timetableEntryRepository.findWithDetailsById(10L)).thenReturn(Optional.of(entry));
        when(userRepository.findById(1L)).thenReturn(Optional.of(faculty));

        AttendanceSubmissionDto.StudentAttendanceEntry s1 = new AttendanceSubmissionDto.StudentAttendanceEntry();
        s1.setStudentId(50L);
        s1.setStatus(AttendanceStatus.PRESENT);

        AttendanceSubmissionDto.StudentAttendanceEntry s2 = new AttendanceSubmissionDto.StudentAttendanceEntry();
        s2.setStudentId(50L);
        s2.setStatus(AttendanceStatus.ABSENT);

        AttendanceSubmissionDto dto = new AttendanceSubmissionDto();
        dto.setTimetableEntryId(10L);
        dto.setSessionDate(LocalDate.now());
        dto.setEntries(List.of(s1, s2));

        assertThrows(BusinessValidationException.class,
                () -> attendanceService.saveAttendance(dto, 1L, "fac@edutime.local", "FACULTY"));
        verify(attendanceRecordRepository, never()).save(any());
    }

    private AttendanceRecord record(AttendanceStatus status) {
        AttendanceRecord ar = new AttendanceRecord();
        ar.setStatus(status);
        return ar;
    }
}
