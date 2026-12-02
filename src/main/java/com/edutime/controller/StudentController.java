package com.edutime.controller;

import com.edutime.dto.CourseAttendanceSummaryDto;
import com.edutime.entity.AttendanceRecord;
import com.edutime.entity.TimetableEntry;
import com.edutime.entity.User;
import com.edutime.entity.enums.Role;
import com.edutime.repository.StudentEnrollmentRepository;
import com.edutime.security.CustomUserDetails;
import com.edutime.service.AcademicActivityService;
import com.edutime.service.AttendanceService;
import com.edutime.service.TimetableService;
import com.edutime.service.UserService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Controller
@RequestMapping("/student")
public class StudentController {

    private final UserService userService;
    private final TimetableService timetableService;
    private final AttendanceService attendanceService;
    private final AcademicActivityService activityService;
    private final StudentEnrollmentRepository studentEnrollmentRepository;

    public StudentController(UserService userService,
                             TimetableService timetableService,
                             AttendanceService attendanceService,
                             AcademicActivityService activityService,
                             StudentEnrollmentRepository studentEnrollmentRepository) {
        this.userService = userService;
        this.timetableService = timetableService;
        this.attendanceService = attendanceService;
        this.activityService = activityService;
        this.studentEnrollmentRepository = studentEnrollmentRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        User student = userService.getUserWithDetails(currentUser.getId());
        Long cohortId = student.getCohort() != null ? student.getCohort().getId() : null;

        List<TimetableEntry> allClasses = timetableService.getActiveStudentTimetable(student.getId(), cohortId);
        DayOfWeek todayDow = LocalDate.now().getDayOfWeek();
        LocalTime nowTime = LocalTime.now();

        List<TimetableEntry> todaysClasses = allClasses.stream()
                .filter(e -> e.getDayOfWeek() == todayDow)
                .toList();
        List<TimetableEntry> upcomingClasses = todaysClasses.stream()
                .filter(e -> e.getEndTime().isAfter(nowTime))
                .toList();

        List<CourseAttendanceSummaryDto> courseSummaries = attendanceService.getStudentCourseSummaries(student.getId());
        double overallPercentage = attendanceService.calculateOverallStudentPercentage(courseSummaries);
        List<CourseAttendanceSummaryDto> lowAttendanceCourses = courseSummaries.stream()
                .filter(CourseAttendanceSummaryDto::isBelowThreshold)
                .toList();

        List<AttendanceRecord> recentRecords = attendanceService.getStudentAttendanceHistory(student.getId(), null, null, null)
                .stream()
                .limit(8)
                .toList();

        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("student", student);
        model.addAttribute("todaysClasses", todaysClasses);
        model.addAttribute("upcomingClasses", upcomingClasses);
        model.addAttribute("overallPercentage", overallPercentage);
        model.addAttribute("courseSummaries", courseSummaries);
        model.addAttribute("lowAttendanceCourses", lowAttendanceCourses);
        model.addAttribute("minimumThreshold", attendanceService.getMinimumThreshold());
        model.addAttribute("lateCountedAsPresent", attendanceService.isLateCountedAsPresent());
        model.addAttribute("recentRecords", recentRecords);
        model.addAttribute("upcomingActivities", activityService.getUpcomingForRole(Role.STUDENT, currentUser.getDepartmentId()));
        return "student/dashboard";
    }

    @GetMapping("/timetable")
    public String timetable(@AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        List<TimetableEntry> entries = timetableService.getActiveStudentTimetable(
                currentUser.getId(), currentUser.getCohortId());

        model.addAttribute("activeNav", "timetable");
        model.addAttribute("entries", entries);
        model.addAttribute("weeklyGrid", timetableService.groupByWeekday(entries));
        model.addAttribute("academicDays", TimetableService.ACADEMIC_DAYS);
        return "student/timetable";
    }

    @GetMapping("/attendance")
    public String attendance(@AuthenticationPrincipal CustomUserDetails currentUser,
                             @RequestParam(required = false) Long courseId,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                             Model model) {
        List<CourseAttendanceSummaryDto> summaries = attendanceService.getStudentCourseSummaries(currentUser.getId());
        List<AttendanceRecord> history = attendanceService.getStudentAttendanceHistory(
                currentUser.getId(), courseId, startDate, endDate);

        model.addAttribute("activeNav", "attendance");
        model.addAttribute("summaries", summaries);
        model.addAttribute("overallPercentage", attendanceService.calculateOverallStudentPercentage(summaries));
        model.addAttribute("history", history);
        model.addAttribute("enrollments", studentEnrollmentRepository.findByStudentIdAndActiveTrueOrderByCourseCodeAsc(currentUser.getId()));
        model.addAttribute("selectedCourseId", courseId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("minimumThreshold", attendanceService.getMinimumThreshold());
        model.addAttribute("lateCountedAsPresent", attendanceService.isLateCountedAsPresent());
        return "student/attendance";
    }

    @GetMapping("/activities")
    public String activities(@AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        model.addAttribute("activeNav", "activities");
        model.addAttribute("activities", activityService.getVisibleForRole(Role.STUDENT, currentUser.getDepartmentId()));
        return "shared/activities-feed";
    }
}
