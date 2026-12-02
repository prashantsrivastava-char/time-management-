package com.edutime.service;

import com.edutime.dto.TimetableEntryFormDto;
import com.edutime.entity.*;
import com.edutime.entity.enums.Role;
import com.edutime.entity.enums.TimetableStatus;
import com.edutime.exception.BusinessValidationException;
import com.edutime.exception.SchedulingConflictException;
import com.edutime.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TimetableServiceTest {

    @Mock private TimetableEntryRepository timetableRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private UserRepository userRepository;
    @Mock private ClassroomRepository classroomRepository;
    @Mock private CohortRepository cohortRepository;
    @Mock private StudentEnrollmentRepository studentEnrollmentRepository;
    @Mock private AuditLogService auditLogService;

    @InjectMocks
    private TimetableService timetableService;

    private Course course;
    private User faculty;
    private Classroom classroom;
    private Cohort cohort;

    @BeforeEach
    void setUp() {
        course = new Course();
        course.setId(1L);
        course.setCode("CS201");
        course.setActive(true);

        faculty = new User();
        faculty.setId(10L);
        faculty.setFullName("Dr. Priya Nair");
        faculty.setRole(Role.FACULTY);
        faculty.setActive(true);

        classroom = new Classroom();
        classroom.setId(20L);
        classroom.setRoomCode("LH-101");
        classroom.setActive(true);

        cohort = new Cohort();
        cohort.setId(30L);
        cohort.setCode("CSE-Y2-A");
        cohort.setAcademicTerm("2026-2027 Odd");
        cohort.setActive(true);
    }

    @Test
    void shouldCreateValidTimetableEntryWhenNoConflictsExist() {
        TimetableEntryFormDto dto = buildDto(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 0));

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(userRepository.findById(10L)).thenReturn(Optional.of(faculty));
        when(classroomRepository.findById(20L)).thenReturn(Optional.of(classroom));
        when(cohortRepository.findById(30L)).thenReturn(Optional.of(cohort));
        when(timetableRepository.findOverlappingConflicts(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of());
        when(timetableRepository.save(any(TimetableEntry.class))).thenAnswer(inv -> {
            TimetableEntry saved = inv.getArgument(0);
            saved.setId(100L);
            return saved;
        });

        TimetableEntry saved = timetableService.saveTimetableEntry(dto, "admin@edutime.local", "ADMIN");
        assertNotNull(saved);
        assertEquals(100L, saved.getId());
        assertEquals(TimetableStatus.ACTIVE, saved.getStatus());
        verify(auditLogService).record(eq("admin@edutime.local"), eq("ADMIN"), eq("CREATE_TIMETABLE"), eq("TimetableEntry"), eq(100L), anyString());
    }

    @Test
    void shouldRejectInvalidTimeRangeWhenStartIsEqualOrAfterEnd() {
        TimetableEntryFormDto equalDto = buildDto(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(10, 0));
        assertThrows(BusinessValidationException.class,
                () -> timetableService.saveTimetableEntry(equalDto, "admin@edutime.local", "ADMIN"));

        TimetableEntryFormDto reversedDto = buildDto(DayOfWeek.MONDAY, LocalTime.of(11, 0), LocalTime.of(10, 0));
        assertThrows(BusinessValidationException.class,
                () -> timetableService.saveTimetableEntry(reversedDto, "admin@edutime.local", "ADMIN"));
    }

    @Test
    void shouldDetectFacultyConflict() {
        TimetableEntryFormDto dto = buildDto(DayOfWeek.MONDAY, LocalTime.of(9, 30), LocalTime.of(10, 30));
        TimetableEntry existing = buildExistingEntry(10L, 99L, 99L, LocalTime.of(9, 0), LocalTime.of(10, 0));

        stubReferences();
        when(timetableRepository.findOverlappingConflicts(any(), eq(DayOfWeek.MONDAY),
                eq(LocalTime.of(9, 30)), eq(LocalTime.of(10, 30)), eq(10L), eq(20L), eq(30L), isNull()))
                .thenReturn(List.of(existing));

        SchedulingConflictException ex = assertThrows(SchedulingConflictException.class,
                () -> timetableService.saveTimetableEntry(dto, "admin@edutime.local", "ADMIN"));
        assertTrue(ex.getMessage().contains("Faculty Dr. Priya Nair"));
    }

    @Test
    void shouldDetectClassroomConflict() {
        TimetableEntryFormDto dto = buildDto(DayOfWeek.TUESDAY, LocalTime.of(14, 0), LocalTime.of(15, 0));
        TimetableEntry existing = buildExistingEntry(99L, 20L, 99L, LocalTime.of(14, 30), LocalTime.of(15, 30));

        stubReferences();
        when(timetableRepository.findOverlappingConflicts(any(), eq(DayOfWeek.TUESDAY),
                eq(LocalTime.of(14, 0)), eq(LocalTime.of(15, 0)), eq(10L), eq(20L), eq(30L), isNull()))
                .thenReturn(List.of(existing));

        SchedulingConflictException ex = assertThrows(SchedulingConflictException.class,
                () -> timetableService.saveTimetableEntry(dto, "admin@edutime.local", "ADMIN"));
        assertTrue(ex.getMessage().contains("Classroom LH-101"));
    }

    @Test
    void shouldDetectStudentCohortConflict() {
        TimetableEntryFormDto dto = buildDto(DayOfWeek.WEDNESDAY, LocalTime.of(11, 0), LocalTime.of(12, 0));
        TimetableEntry existing = buildExistingEntry(99L, 99L, 30L, LocalTime.of(10, 30), LocalTime.of(11, 30));

        stubReferences();
        when(timetableRepository.findOverlappingConflicts(any(), eq(DayOfWeek.WEDNESDAY),
                eq(LocalTime.of(11, 0)), eq(LocalTime.of(12, 0)), eq(10L), eq(20L), eq(30L), isNull()))
                .thenReturn(List.of(existing));

        SchedulingConflictException ex = assertThrows(SchedulingConflictException.class,
                () -> timetableService.saveTimetableEntry(dto, "admin@edutime.local", "ADMIN"));
        assertTrue(ex.getMessage().contains("Student cohort CSE-Y2-A"));
    }

    @Test
    void shouldAllowAdjacentNonOverlappingPeriods() {
        TimetableEntryFormDto dto = buildDto(DayOfWeek.THURSDAY, LocalTime.of(10, 0), LocalTime.of(11, 0));
        stubReferences();
        when(timetableRepository.findOverlappingConflicts(any(), eq(DayOfWeek.THURSDAY),
                eq(LocalTime.of(10, 0)), eq(LocalTime.of(11, 0)), eq(10L), eq(20L), eq(30L), isNull()))
                .thenReturn(List.of());
        when(timetableRepository.save(any(TimetableEntry.class))).thenAnswer(inv -> inv.getArgument(0));

        TimetableEntry saved = timetableService.saveTimetableEntry(dto, "admin@edutime.local", "ADMIN");
        assertNotNull(saved);
        assertEquals(60, saved.getDurationMinutes());
    }

    private void stubReferences() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(userRepository.findById(10L)).thenReturn(Optional.of(faculty));
        when(classroomRepository.findById(20L)).thenReturn(Optional.of(classroom));
        when(cohortRepository.findById(30L)).thenReturn(Optional.of(cohort));
    }

    private TimetableEntryFormDto buildDto(DayOfWeek day, LocalTime start, LocalTime end) {
        TimetableEntryFormDto dto = new TimetableEntryFormDto();
        dto.setCourseId(1L);
        dto.setFacultyId(10L);
        dto.setClassroomId(20L);
        dto.setCohortId(30L);
        dto.setDayOfWeek(day);
        dto.setStartTime(start);
        dto.setEndTime(end);
        return dto;
    }

    private TimetableEntry buildExistingEntry(Long facId, Long roomId, Long cohortId, LocalTime start, LocalTime end) {
        User f = new User();
        f.setId(facId);
        f.setFullName(facId.equals(10L) ? "Dr. Priya Nair" : "Other Faculty");

        Classroom r = new Classroom();
        r.setId(roomId);
        r.setRoomCode(roomId.equals(20L) ? "LH-101" : "LH-999");

        Cohort co = new Cohort();
        co.setId(cohortId);
        co.setCode(cohortId.equals(30L) ? "CSE-Y2-A" : "OTHER-COHORT");

        TimetableEntry e = new TimetableEntry();
        e.setId(500L);
        e.setCourse(course);
        e.setFaculty(f);
        e.setClassroom(r);
        e.setCohort(co);
        e.setDayOfWeek(DayOfWeek.MONDAY);
        e.setStartTime(start);
        e.setEndTime(end);
        e.setStatus(TimetableStatus.ACTIVE);
        return e;
    }
}
