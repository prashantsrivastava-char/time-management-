package com.edutime.service;

import com.edutime.dto.FacultyWorkloadDto;
import com.edutime.entity.FacultyCourseAssignment;
import com.edutime.entity.TimetableEntry;
import com.edutime.entity.User;
import com.edutime.entity.enums.Role;
import com.edutime.entity.enums.TimetableStatus;
import com.edutime.repository.FacultyCourseAssignmentRepository;
import com.edutime.repository.TimetableEntryRepository;
import com.edutime.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Calculates scheduled teaching hours from ACTIVE timetable entries.
 * Note: Represents scheduled classroom teaching periods only, not non-teaching employment hours.
 */
@Service
public class FacultyWorkloadService {

    private final TimetableEntryRepository timetableEntryRepository;
    private final UserRepository userRepository;
    private final FacultyCourseAssignmentRepository assignmentRepository;

    public FacultyWorkloadService(TimetableEntryRepository timetableEntryRepository,
                                  UserRepository userRepository,
                                  FacultyCourseAssignmentRepository assignmentRepository) {
        this.timetableEntryRepository = timetableEntryRepository;
        this.userRepository = userRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional(readOnly = true)
    public List<FacultyWorkloadDto> calculateAllFacultyWorkloads(Long departmentId) {
        List<User> facultyList = userRepository.findByRoleAndActiveTrueOrderByFullNameAsc(Role.FACULTY);
        if (departmentId != null) {
            facultyList = facultyList.stream()
                    .filter(f -> f.getDepartment() != null && f.getDepartment().getId().equals(departmentId))
                    .toList();
        }

        List<TimetableEntry> activeEntries = timetableEntryRepository.findByStatusOrderByDayOfWeekAscStartTimeAsc(TimetableStatus.ACTIVE);
        Map<Long, List<TimetableEntry>> entriesByFaculty = activeEntries.stream()
                .collect(Collectors.groupingBy(e -> e.getFaculty().getId()));

        List<FacultyCourseAssignment> assignments = assignmentRepository.findAllByOrderByAssignedAtDesc();
        Map<Long, List<String>> coursesByFaculty = assignments.stream()
                .filter(FacultyCourseAssignment::isActive)
                .collect(Collectors.groupingBy(
                        a -> a.getFaculty().getId(),
                        Collectors.mapping(a -> a.getCourse().getCode(), Collectors.toList())
                ));

        List<FacultyWorkloadDto> results = new ArrayList<>();
        for (User faculty : facultyList) {
            List<TimetableEntry> entries = entriesByFaculty.getOrDefault(faculty.getId(), List.of());
            List<String> courseCodes = coursesByFaculty.getOrDefault(faculty.getId(), List.of());
            results.add(buildWorkloadDto(faculty, entries, courseCodes));
        }
        return results;
    }

    @Transactional(readOnly = true)
    public FacultyWorkloadDto calculateFacultyWorkload(User faculty) {
        List<TimetableEntry> entries = timetableEntryRepository
                .findByFacultyIdAndStatusOrderByDayOfWeekAscStartTimeAsc(faculty.getId(), TimetableStatus.ACTIVE);
        List<String> courseCodes = assignmentRepository.findByFacultyIdAndActiveTrueOrderByCourseCodeAsc(faculty.getId())
                .stream()
                .map(a -> a.getCourse().getCode())
                .toList();
        return buildWorkloadDto(faculty, entries, courseCodes);
    }

    public FacultyWorkloadDto buildWorkloadDto(User faculty, List<TimetableEntry> entries, List<String> assignedCourses) {
        FacultyWorkloadDto dto = new FacultyWorkloadDto();
        dto.setFacultyId(faculty.getId());
        dto.setInstitutionalId(faculty.getInstitutionalId());
        dto.setFacultyName(faculty.getFullName());
        dto.setEmail(faculty.getEmail());
        dto.setDepartmentName(faculty.getDepartment() != null ? faculty.getDepartment().getName() : "Unassigned");
        dto.setActiveClassCount(entries.size());
        dto.setAssignedCourseCodes(assignedCourses.stream().distinct().sorted().toList());

        Map<DayOfWeek, List<TimetableEntry>> byDay = entries.stream()
                .collect(Collectors.groupingBy(TimetableEntry::getDayOfWeek));

        Map<DayOfWeek, Long> dailyMinutes = new LinkedHashMap<>();
        long totalMinutes = 0;
        for (DayOfWeek day : TimetableService.ACADEMIC_DAYS) {
            long mins = computeMergedMinutes(byDay.getOrDefault(day, List.of()));
            dailyMinutes.put(day, mins);
            totalMinutes += mins;
        }
        dto.setDailyMinutes(dailyMinutes);
        dto.setWeeklyTotalMinutes(totalMinutes);
        return dto;
    }

    /**
     * Merges any overlapping intervals on the same day before summing duration,
     * guaranteeing overlapping periods are never double-counted.
     */
    public long computeMergedMinutes(List<TimetableEntry> dayEntries) {
        if (dayEntries == null || dayEntries.isEmpty()) {
            return 0L;
        }
        List<TimetableEntry> sorted = dayEntries.stream()
                .filter(e -> e.getStartTime() != null && e.getEndTime() != null && e.getStartTime().isBefore(e.getEndTime()))
                .sorted(Comparator.comparing(TimetableEntry::getStartTime))
                .toList();
        if (sorted.isEmpty()) {
            return 0L;
        }

        long totalMinutes = 0L;
        LocalTime currentStart = sorted.get(0).getStartTime();
        LocalTime currentEnd = sorted.get(0).getEndTime();

        for (int i = 1; i < sorted.size(); i++) {
            TimetableEntry next = sorted.get(i);
            if (!next.getStartTime().isAfter(currentEnd)) {
                if (next.getEndTime().isAfter(currentEnd)) {
                    currentEnd = next.getEndTime();
                }
            } else {
                totalMinutes += Duration.between(currentStart, currentEnd).toMinutes();
                currentStart = next.getStartTime();
                currentEnd = next.getEndTime();
            }
        }
        totalMinutes += Duration.between(currentStart, currentEnd).toMinutes();
        return totalMinutes;
    }
}
