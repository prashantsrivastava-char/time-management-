package com.edutime.service;

import com.edutime.dto.AdminDashboardStatsDto;
import com.edutime.dto.CourseAttendanceSummaryDto;
import com.edutime.entity.AttendanceRecord;
import com.edutime.entity.Course;
import com.edutime.entity.enums.AttendanceStatus;
import com.edutime.entity.enums.Role;
import com.edutime.entity.enums.TimetableStatus;
import com.edutime.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardAndReportService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final DepartmentRepository departmentRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AttendanceService attendanceService;

    public DashboardAndReportService(UserRepository userRepository,
                                     CourseRepository courseRepository,
                                     DepartmentRepository departmentRepository,
                                     TimetableEntryRepository timetableEntryRepository,
                                     AttendanceRecordRepository attendanceRecordRepository,
                                     AttendanceService attendanceService) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.departmentRepository = departmentRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.attendanceService = attendanceService;
    }

    @Transactional(readOnly = true)
    public AdminDashboardStatsDto getAdminStats() {
        AdminDashboardStatsDto dto = new AdminDashboardStatsDto();
        dto.setTotalStudents(userRepository.countByRoleAndActiveTrue(Role.STUDENT));
        dto.setTotalFaculty(userRepository.countByRoleAndActiveTrue(Role.FACULTY));
        dto.setTotalCourses(courseRepository.countByActiveTrue());
        dto.setTotalDepartments(departmentRepository.countByActiveTrue());

        DayOfWeek today = LocalDate.now().getDayOfWeek();
        dto.setClassesToday(timetableEntryRepository.countByDayOfWeekAndStatus(today, TimetableStatus.ACTIVE));

        long present = attendanceRecordRepository.countByStatus(AttendanceStatus.PRESENT);
        long late = attendanceRecordRepository.countByStatus(AttendanceStatus.LATE);
        long absent = attendanceRecordRepository.countByStatus(AttendanceStatus.ABSENT);
        long total = present + late + absent;

        dto.setPresentCount(present);
        dto.setLateCount(late);
        dto.setAbsentCount(absent);
        dto.setTotalAttendanceRecords(total);

        long attended = attendanceService.isLateCountedAsPresent() ? (present + late) : present;
        dto.setOverallAttendanceRate(attendanceService.calculatePercentage(attended, total));
        return dto;
    }

    @Transactional(readOnly = true)
    public List<CourseAttendanceSummaryDto> getCourseAttendanceReport(Long courseId, Long facultyId,
                                                                      LocalDate startDate, LocalDate endDate) {
        List<AttendanceRecord> records = attendanceRecordRepository
                .searchAttendanceRecords(courseId, null, facultyId, startDate, endDate);

        Map<Long, List<AttendanceRecord>> byCourse = records.stream()
                .collect(Collectors.groupingBy(r -> r.getClassSession().getTimetableEntry().getCourse().getId()));

        List<Course> courses = courseId != null
                ? courseRepository.findById(courseId).map(List::of).orElse(List.of())
                : courseRepository.findByActiveTrueOrderByCodeAsc();

        List<CourseAttendanceSummaryDto> summaries = new ArrayList<>();
        for (Course course : courses) {
            List<AttendanceRecord> courseRecords = byCourse.getOrDefault(course.getId(), List.of());
            if (facultyId == null || !courseRecords.isEmpty()) {
                summaries.add(attendanceService.buildCourseSummary(course, courseRecords));
            }
        }
        return summaries;
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecord> searchAttendanceReport(Long courseId, Long studentId, Long facultyId,
                                                         LocalDate startDate, LocalDate endDate) {
        return attendanceRecordRepository.searchAttendanceRecords(courseId, studentId, facultyId, startDate, endDate);
    }

    /**
     * Escapes CSV cell values per RFC 4180 and neutralizes spreadsheet formula injection (=, +, -, @).
     */
    public String escapeCsv(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw;
        if (!value.isEmpty()) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@') {
                value = "'" + value;
            }
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        if (needsQuotes) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
