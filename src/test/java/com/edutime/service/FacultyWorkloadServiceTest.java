package com.edutime.service;

import com.edutime.dto.FacultyWorkloadDto;
import com.edutime.entity.TimetableEntry;
import com.edutime.entity.User;
import com.edutime.repository.FacultyCourseAssignmentRepository;
import com.edutime.repository.TimetableEntryRepository;
import com.edutime.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
class FacultyWorkloadServiceTest {

    @Mock private TimetableEntryRepository timetableEntryRepository;
    @Mock private UserRepository userRepository;
    @Mock private FacultyCourseAssignmentRepository assignmentRepository;

    @InjectMocks
    private FacultyWorkloadService workloadService;

    @Test
    void shouldMergeOverlappingPeriodsWithoutDoubleCounting() {
        TimetableEntry e1 = entry(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 30));   // 90m
        TimetableEntry e2 = entry(DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(11, 0));  // overlaps 30m -> merged 9:00-11:00 = 120m
        TimetableEntry e3 = entry(DayOfWeek.MONDAY, LocalTime.of(13, 0), LocalTime.of(14, 0));  // separate 60m

        long merged = workloadService.computeMergedMinutes(List.of(e1, e2, e3));
        assertEquals(180L, merged);
    }

    @Test
    void shouldBuildWeeklyWorkloadSummaryAccurately() {
        User faculty = new User();
        faculty.setId(1L);
        faculty.setInstitutionalId("FAC-101");
        faculty.setFullName("Dr. Priya Nair");
        faculty.setEmail("priya@edutime.local");

        List<TimetableEntry> entries = List.of(
                entry(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(10, 30)),
                entry(DayOfWeek.WEDNESDAY, LocalTime.of(10, 30), LocalTime.of(12, 0))
        );

        FacultyWorkloadDto dto = workloadService.buildWorkloadDto(faculty, entries, List.of("CS201"));
        assertEquals(180L, dto.getWeeklyTotalMinutes());
        assertEquals("3h 00m", dto.getWeeklyHoursFormatted());
        assertEquals(2, dto.getActiveClassCount());
    }

    private TimetableEntry entry(DayOfWeek day, LocalTime start, LocalTime end) {
        TimetableEntry e = new TimetableEntry();
        e.setDayOfWeek(day);
        e.setStartTime(start);
        e.setEndTime(end);
        return e;
    }
}
