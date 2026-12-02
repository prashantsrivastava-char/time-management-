package com.edutime.controller;

import com.edutime.dto.AttendanceSubmissionDto;
import com.edutime.dto.FacultyWorkloadDto;
import com.edutime.entity.ClassSession;
import com.edutime.entity.TimetableEntry;
import com.edutime.entity.User;
import com.edutime.entity.enums.AttendanceStatus;
import com.edutime.entity.enums.Role;
import com.edutime.exception.BusinessValidationException;
import com.edutime.repository.AttendanceRecordRepository;
import com.edutime.repository.ClassSessionRepository;
import com.edutime.repository.FacultyCourseAssignmentRepository;
import com.edutime.security.CustomUserDetails;
import com.edutime.service.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/faculty")
public class FacultyController {

    private final TimetableService timetableService;
    private final FacultyWorkloadService workloadService;
    private final AttendanceService attendanceService;
    private final AcademicActivityService activityService;
    private final UserService userService;
    private final FacultyCourseAssignmentRepository facultyAssignmentRepository;
    private final ClassSessionRepository classSessionRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;

    public FacultyController(TimetableService timetableService,
                             FacultyWorkloadService workloadService,
                             AttendanceService attendanceService,
                             AcademicActivityService activityService,
                             UserService userService,
                             FacultyCourseAssignmentRepository facultyAssignmentRepository,
                             ClassSessionRepository classSessionRepository,
                             AttendanceRecordRepository attendanceRecordRepository) {
        this.timetableService = timetableService;
        this.workloadService = workloadService;
        this.attendanceService = attendanceService;
        this.activityService = activityService;
        this.userService = userService;
        this.facultyAssignmentRepository = facultyAssignmentRepository;
        this.classSessionRepository = classSessionRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        User faculty = userService.getUserWithDetails(currentUser.getId());
        List<TimetableEntry> allClasses = timetableService.getActiveFacultyTimetable(faculty.getId());

        LocalDate today = LocalDate.now();
        DayOfWeek todayDow = today.getDayOfWeek();
        LocalTime nowTime = LocalTime.now();

        List<TimetableEntry> todaysClasses = allClasses.stream()
                .filter(e -> e.getDayOfWeek() == todayDow)
                .toList();

        List<TimetableEntry> upcomingClasses = todaysClasses.stream()
                .filter(e -> e.getEndTime().isAfter(nowTime))
                .toList();

        // Attendance tasks: today's classes that do not yet have a recorded session for today
        Set<Long> recordedTodayEntryIds = todaysClasses.stream()
                .filter(e -> classSessionRepository.existsByTimetableEntryIdAndSessionDate(e.getId(), today))
                .map(TimetableEntry::getId)
                .collect(Collectors.toSet());

        List<TimetableEntry> pendingAttendanceToday = todaysClasses.stream()
                .filter(e -> !recordedTodayEntryIds.contains(e.getId()))
                .toList();

        FacultyWorkloadDto workload = workloadService.calculateFacultyWorkload(faculty);

        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("faculty", faculty);
        model.addAttribute("todaysClasses", todaysClasses);
        model.addAttribute("upcomingClasses", upcomingClasses);
        model.addAttribute("pendingAttendanceToday", pendingAttendanceToday);
        model.addAttribute("recordedTodayEntryIds", recordedTodayEntryIds);
        model.addAttribute("workload", workload);
        model.addAttribute("assignedCourses", facultyAssignmentRepository.findByFacultyIdAndActiveTrueOrderByCourseCodeAsc(faculty.getId()));
        model.addAttribute("recentAttendanceUpdates",
                attendanceRecordRepository.findTop10ByClassSessionTimetableEntryFacultyIdOrderByUpdatedAtDesc(faculty.getId()));
        model.addAttribute("upcomingActivities", activityService.getUpcomingForRole(Role.FACULTY, currentUser.getDepartmentId()));
        return "faculty/dashboard";
    }

    @GetMapping("/timetable")
    public String timetable(@AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        List<TimetableEntry> entries = timetableService.getActiveFacultyTimetable(currentUser.getId());
        model.addAttribute("activeNav", "timetable");
        model.addAttribute("entries", entries);
        model.addAttribute("weeklyGrid", timetableService.groupByWeekday(entries));
        model.addAttribute("academicDays", TimetableService.ACADEMIC_DAYS);
        model.addAttribute("todayDate", LocalDate.now());
        return "faculty/timetable";
    }

    @GetMapping("/workload")
    public String workload(@AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        User faculty = userService.getUserWithDetails(currentUser.getId());
        model.addAttribute("activeNav", "workload");
        model.addAttribute("workload", workloadService.calculateFacultyWorkload(faculty));
        model.addAttribute("entries", timetableService.getActiveFacultyTimetable(faculty.getId()));
        model.addAttribute("academicDays", TimetableService.ACADEMIC_DAYS);
        return "faculty/workload";
    }

    @GetMapping("/attendance")
    public String attendanceHome(@AuthenticationPrincipal CustomUserDetails currentUser,
                                 @RequestParam(required = false) Long courseId,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                                 Model model) {
        List<TimetableEntry> assignedClasses = timetableService.getActiveFacultyTimetable(currentUser.getId());
        List<ClassSession> sessions = attendanceService.getFacultySessions(currentUser.getId(), courseId, startDate, endDate);

        model.addAttribute("activeNav", "attendance");
        model.addAttribute("assignedClasses", assignedClasses);
        model.addAttribute("sessions", sessions);
        model.addAttribute("assignedCourses", facultyAssignmentRepository.findByFacultyIdAndActiveTrueOrderByCourseCodeAsc(currentUser.getId()));
        model.addAttribute("selectedCourseId", courseId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("todayDate", LocalDate.now());
        return "faculty/attendance";
    }

    @GetMapping("/attendance/mark")
    public String markAttendanceForm(@RequestParam Long timetableEntryId,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                     @AuthenticationPrincipal CustomUserDetails currentUser,
                                     Model model) {
        LocalDate sessionDate = date != null ? date : LocalDate.now();
        TimetableEntry entry = attendanceService.getAuthorizedTimetableEntry(timetableEntryId, currentUser.getId());
        AttendanceSubmissionDto submission = attendanceService.prepareAttendanceSheet(timetableEntryId, sessionDate, currentUser.getId());

        model.addAttribute("activeNav", "attendance");
        model.addAttribute("timetableEntry", entry);
        model.addAttribute("submission", submission);
        model.addAttribute("statuses", AttendanceStatus.values());
        return "faculty/attendance-mark";
    }

    @PostMapping("/attendance/mark")
    public String saveAttendance(@Valid @ModelAttribute("submission") AttendanceSubmissionDto submission,
                                 BindingResult bindingResult,
                                 @AuthenticationPrincipal CustomUserDetails currentUser,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        TimetableEntry entry = attendanceService.getAuthorizedTimetableEntry(submission.getTimetableEntryId(), currentUser.getId());
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "attendance");
            model.addAttribute("timetableEntry", entry);
            model.addAttribute("statuses", AttendanceStatus.values());
            return "faculty/attendance-mark";
        }
        try {
            ClassSession saved = attendanceService.saveAttendance(
                    submission, currentUser.getId(), currentUser.getEmail(), currentUser.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Attendance saved for " + entry.getCourse().getCode() + " on " + saved.getSessionDate() + ".");
            return "redirect:/faculty/attendance/session/" + saved.getId();
        } catch (BusinessValidationException ex) {
            model.addAttribute("activeNav", "attendance");
            model.addAttribute("timetableEntry", entry);
            model.addAttribute("statuses", AttendanceStatus.values());
            model.addAttribute("errorMessage", ex.getMessage());
            return "faculty/attendance-mark";
        }
    }

    @GetMapping("/attendance/session/{sessionId}")
    public String viewSessionDetails(@PathVariable Long sessionId,
                                     @AuthenticationPrincipal CustomUserDetails currentUser,
                                     Model model) {
        ClassSession session = attendanceService.getAuthorizedSession(sessionId, currentUser.getId());
        model.addAttribute("activeNav", "attendance");
        model.addAttribute("classSession", session);
        model.addAttribute("records", attendanceService.getSessionRecords(sessionId));
        return "faculty/attendance-session";
    }

    @GetMapping("/activities")
    public String activities(@AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        model.addAttribute("activeNav", "activities");
        model.addAttribute("activities", activityService.getVisibleForRole(Role.FACULTY, currentUser.getDepartmentId()));
        return "shared/activities-feed";
    }
}
