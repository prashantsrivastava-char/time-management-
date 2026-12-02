package com.edutime.controller;

import com.edutime.core.export.ReportExporter;
import com.edutime.entity.AttendanceRecord;
import com.edutime.entity.enums.Role;
import com.edutime.entity.enums.TimetableStatus;
import com.edutime.exception.BusinessValidationException;
import com.edutime.security.CustomUserDetails;
import com.edutime.service.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/reports")
public class ReportController {

    private final DashboardAndReportService reportService;
    private final AttendanceService attendanceService;
    private final FacultyWorkloadService workloadService;
    private final TimetableService timetableService;
    private final AcademicStructureService academicService;
    private final UserService userService;
    private final Map<String, ReportExporter<AttendanceRecord>> exportersByFormat;

    public ReportController(DashboardAndReportService reportService,
                            AttendanceService attendanceService,
                            FacultyWorkloadService workloadService,
                            TimetableService timetableService,
                            AcademicStructureService academicService,
                            UserService userService,
                            List<ReportExporter<AttendanceRecord>> exporters) {
        this.reportService = reportService;
        this.attendanceService = attendanceService;
        this.workloadService = workloadService;
        this.timetableService = timetableService;
        this.academicService = academicService;
        this.userService = userService;
        this.exportersByFormat = exporters.stream()
                .collect(Collectors.toMap(e -> e.getFormatKey().toLowerCase(), Function.identity()));
    }

    @GetMapping
    public String reportsHub(@AuthenticationPrincipal CustomUserDetails currentUser,
                             @RequestParam(required = false) Long courseId,
                             @RequestParam(required = false) Long studentId,
                             @RequestParam(required = false) Long facultyId,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                             Model model) {
        populateReportModel(currentUser, courseId, studentId, facultyId, startDate, endDate, model);
        return "shared/reports";
    }

    @GetMapping("/print")
    public String printReport(@AuthenticationPrincipal CustomUserDetails currentUser,
                              @RequestParam(required = false) Long courseId,
                              @RequestParam(required = false) Long studentId,
                              @RequestParam(required = false) Long facultyId,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                              Model model) {
        populateReportModel(currentUser, courseId, studentId, facultyId, startDate, endDate, model);
        return "shared/reports-print";
    }

    @GetMapping("/export/attendance.csv")
    public ResponseEntity<byte[]> exportAttendanceCsv(@AuthenticationPrincipal CustomUserDetails currentUser,
                                                      @RequestParam(required = false) Long courseId,
                                                      @RequestParam(required = false) Long studentId,
                                                      @RequestParam(required = false) Long facultyId,
                                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return exportAttendanceByFormat(currentUser, "csv", courseId, studentId, facultyId, startDate, endDate);
    }

    @GetMapping("/export/attendance")
    public ResponseEntity<byte[]> exportAttendanceByFormat(@AuthenticationPrincipal CustomUserDetails currentUser,
                                                           @RequestParam(defaultValue = "csv") String format,
                                                           @RequestParam(required = false) Long courseId,
                                                           @RequestParam(required = false) Long studentId,
                                                           @RequestParam(required = false) Long facultyId,
                                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        ReportExporter<AttendanceRecord> exporter = exportersByFormat.get(format.toLowerCase());
        if (exporter == null) {
            throw new BusinessValidationException("Unsupported export format: " + format);
        }
        Long scopedFacultyId = currentUser.getRole() == Role.FACULTY ? currentUser.getId() : facultyId;
        List<AttendanceRecord> records = reportService.searchAttendanceReport(
                courseId, studentId, scopedFacultyId, startDate, endDate);

        byte[] bytes = exporter.export(records).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=attendance-report." + exporter.getFileExtension())
                .contentType(MediaType.parseMediaType(exporter.getContentType()))
                .body(bytes);
    }

    private void populateReportModel(CustomUserDetails currentUser, Long courseId, Long studentId,
                                     Long facultyId, LocalDate startDate, LocalDate endDate, Model model) {
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        Long scopedFacultyId = isAdmin ? facultyId : currentUser.getId();

        model.addAttribute("activeNav", "reports");
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("selectedCourseId", courseId);
        model.addAttribute("selectedStudentId", studentId);
        model.addAttribute("selectedFacultyId", scopedFacultyId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);

        model.addAttribute("courseSummaries", reportService.getCourseAttendanceReport(courseId, scopedFacultyId, startDate, endDate));
        model.addAttribute("lowAttendanceStudents", attendanceService.findLowAttendanceStudents(courseId, scopedFacultyId, null));
        model.addAttribute("attendanceRecords", reportService.searchAttendanceReport(courseId, studentId, scopedFacultyId, startDate, endDate));
        model.addAttribute("timetableSummary", timetableService.searchTimetable(
                null, courseId, scopedFacultyId, null, null, null, TimetableStatus.ACTIVE));

        if (isAdmin) {
            model.addAttribute("facultyWorkloads", workloadService.calculateAllFacultyWorkloads(null));
            model.addAttribute("facultyList", userService.getActiveFaculty());
            model.addAttribute("studentList", userService.getActiveStudents());
        } else {
            model.addAttribute("facultyWorkloads", List.of(
                    workloadService.calculateFacultyWorkload(userService.getUserWithDetails(currentUser.getId()))));
            model.addAttribute("facultyList", List.of());
            model.addAttribute("studentList", List.of());
        }

        model.addAttribute("courses", academicService.getActiveCourses());
        model.addAttribute("minimumThreshold", attendanceService.getMinimumThreshold());
        model.addAttribute("lateCountedAsPresent", attendanceService.isLateCountedAsPresent());
    }
}
