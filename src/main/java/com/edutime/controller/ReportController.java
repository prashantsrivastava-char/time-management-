package com.edutime.controller;

import com.edutime.entity.AttendanceRecord;
import com.edutime.entity.enums.Role;
import com.edutime.entity.enums.TimetableStatus;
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

@Controller
@RequestMapping("/reports")
public class ReportController {

    private final DashboardAndReportService reportService;
    private final AttendanceService attendanceService;
    private final FacultyWorkloadService workloadService;
    private final TimetableService timetableService;
    private final AcademicStructureService academicService;
    private final UserService userService;

    public ReportController(DashboardAndReportService reportService,
                            AttendanceService attendanceService,
                            FacultyWorkloadService workloadService,
                            TimetableService timetableService,
                            AcademicStructureService academicService,
                            UserService userService) {
        this.reportService = reportService;
        this.attendanceService = attendanceService;
        this.workloadService = workloadService;
        this.timetableService = timetableService;
        this.academicService = academicService;
        this.userService = userService;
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
        Long scopedFacultyId = currentUser.getRole() == Role.FACULTY ? currentUser.getId() : facultyId;
        List<AttendanceRecord> records = reportService.searchAttendanceReport(
                courseId, studentId, scopedFacultyId, startDate, endDate);

        StringBuilder csv = new StringBuilder();
        csv.append("Session Date,Course Code,Course Name,Faculty,Student ID,Student Name,Status,Remarks,Updated At\n");
        for (AttendanceRecord r : records) {
            csv.append(reportService.escapeCsv(r.getClassSession().getSessionDate().toString())).append(',')
               .append(reportService.escapeCsv(r.getClassSession().getTimetableEntry().getCourse().getCode())).append(',')
               .append(reportService.escapeCsv(r.getClassSession().getTimetableEntry().getCourse().getName())).append(',')
               .append(reportService.escapeCsv(r.getClassSession().getTimetableEntry().getFaculty().getFullName())).append(',')
               .append(reportService.escapeCsv(r.getStudent().getInstitutionalId())).append(',')
               .append(reportService.escapeCsv(r.getStudent().getFullName())).append(',')
               .append(reportService.escapeCsv(r.getStatus().name())).append(',')
               .append(reportService.escapeCsv(r.getRemarks())).append(',')
               .append(reportService.escapeCsv(r.getUpdatedAt().toString())).append('\n');
        }

        byte[] bytes = csv.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=attendance-report.csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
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
