package com.edutime.controller;

import com.edutime.dto.TimetableEntryFormDto;
import com.edutime.entity.TimetableEntry;
import com.edutime.entity.enums.TimetableStatus;
import com.edutime.exception.BusinessValidationException;
import com.edutime.security.CustomUserDetails;
import com.edutime.service.AcademicStructureService;
import com.edutime.service.FacultyWorkloadService;
import com.edutime.service.TimetableService;
import com.edutime.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminTimetableAndWorkloadController {

    private final TimetableService timetableService;
    private final AcademicStructureService academicService;
    private final UserService userService;
    private final FacultyWorkloadService workloadService;

    public AdminTimetableAndWorkloadController(TimetableService timetableService,
                                               AcademicStructureService academicService,
                                               UserService userService,
                                               FacultyWorkloadService workloadService) {
        this.timetableService = timetableService;
        this.academicService = academicService;
        this.userService = userService;
        this.workloadService = workloadService;
    }

    @GetMapping("/timetable")
    public String viewTimetable(@RequestParam(required = false) Long departmentId,
                                @RequestParam(required = false) Long courseId,
                                @RequestParam(required = false) Long facultyId,
                                @RequestParam(required = false) Long classroomId,
                                @RequestParam(required = false) Long cohortId,
                                @RequestParam(required = false) DayOfWeek dayOfWeek,
                                @RequestParam(required = false) TimetableStatus status,
                                Model model) {
        List<TimetableEntry> entries = timetableService.searchTimetable(
                departmentId, courseId, facultyId, classroomId, cohortId, dayOfWeek, status);

        model.addAttribute("activeNav", "timetable");
        model.addAttribute("entries", entries);
        model.addAttribute("weeklyGrid", timetableService.groupByWeekday(
                entries.stream().filter(e -> e.getStatus() == TimetableStatus.ACTIVE).toList()));
        model.addAttribute("academicDays", TimetableService.ACADEMIC_DAYS);

        model.addAttribute("selectedDepartmentId", departmentId);
        model.addAttribute("selectedCourseId", courseId);
        model.addAttribute("selectedFacultyId", facultyId);
        model.addAttribute("selectedClassroomId", classroomId);
        model.addAttribute("selectedCohortId", cohortId);
        model.addAttribute("selectedDay", dayOfWeek);
        model.addAttribute("selectedStatus", status);

        populateTimetableRefs(model);
        return "admin/timetable";
    }

    @GetMapping("/timetable/new")
    public String newTimetableForm(Model model) {
        model.addAttribute("activeNav", "timetable");
        model.addAttribute("timetableForm", new TimetableEntryFormDto());
        model.addAttribute("isEdit", false);
        populateTimetableRefs(model);
        return "admin/timetable-form";
    }

    @GetMapping("/timetable/{id}/edit")
    public String editTimetableForm(@PathVariable Long id, Model model) {
        TimetableEntry entry = timetableService.getByIdWithDetails(id);
        model.addAttribute("activeNav", "timetable");
        model.addAttribute("timetableForm", timetableService.toFormDto(entry));
        model.addAttribute("isEdit", true);
        populateTimetableRefs(model);
        return "admin/timetable-form";
    }

    @PostMapping("/timetable")
    public String saveTimetable(@Valid @ModelAttribute("timetableForm") TimetableEntryFormDto form,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal CustomUserDetails actor,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        boolean isEdit = form.getId() != null;
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "timetable");
            model.addAttribute("isEdit", isEdit);
            populateTimetableRefs(model);
            return "admin/timetable-form";
        }
        try {
            timetableService.saveTimetableEntry(form, actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage",
                    isEdit ? "Timetable entry updated without conflicts." : "Class schedule created without conflicts.");
            return "redirect:/admin/timetable";
        } catch (BusinessValidationException ex) {
            model.addAttribute("activeNav", "timetable");
            model.addAttribute("isEdit", isEdit);
            model.addAttribute("errorMessage", ex.getMessage());
            populateTimetableRefs(model);
            return "admin/timetable-form";
        }
    }

    @PostMapping("/timetable/{id}/cancel")
    public String cancelTimetableEntry(@PathVariable Long id,
                                       @AuthenticationPrincipal CustomUserDetails actor,
                                       RedirectAttributes redirectAttributes) {
        timetableService.cancelEntry(id, actor.getEmail(), actor.getRole().name());
        redirectAttributes.addFlashAttribute("successMessage", "Class schedule cancelled.");
        return "redirect:/admin/timetable";
    }

    @PostMapping("/timetable/{id}/restore")
    public String restoreTimetableEntry(@PathVariable Long id,
                                        @AuthenticationPrincipal CustomUserDetails actor,
                                        RedirectAttributes redirectAttributes) {
        try {
            timetableService.restoreEntry(id, actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage", "Class schedule restored without conflicts.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/timetable";
    }

    @PostMapping("/timetable/check-conflict")
    @ResponseBody
    public java.util.Map<String, Object> previewConflict(@RequestParam(required = false) Long id,
                                                         @RequestParam(required = false) Long facultyId,
                                                         @RequestParam(required = false) Long classroomId,
                                                         @RequestParam(required = false) Long cohortId,
                                                         @RequestParam(required = false) DayOfWeek dayOfWeek,
                                                         @RequestParam(required = false) java.time.LocalTime startTime,
                                                         @RequestParam(required = false) java.time.LocalTime endTime) {
        java.util.Map<String, Object> response = new java.util.LinkedHashMap<>();
        if (facultyId == null || classroomId == null || cohortId == null || dayOfWeek == null || startTime == null || endTime == null) {
            response.put("valid", false);
            response.put("conflicts", List.of("Select faculty, classroom, cohort, weekday, start time, and end time first."));
            return response;
        }
        try {
            List<String> conflicts = timetableService.previewConflicts(id, dayOfWeek, startTime, endTime, facultyId, classroomId, cohortId);
            response.put("valid", conflicts.isEmpty());
            response.put("conflicts", conflicts);
        } catch (BusinessValidationException ex) {
            response.put("valid", false);
            response.put("conflicts", List.of(ex.getMessage()));
        }
        return response;
    }

    @GetMapping("/workload")
    public String facultyWorkload(@RequestParam(required = false) Long departmentId, Model model) {
        model.addAttribute("activeNav", "workload");
        model.addAttribute("workloads", workloadService.calculateAllFacultyWorkloads(departmentId));
        model.addAttribute("departments", academicService.getAllDepartments());
        model.addAttribute("selectedDepartmentId", departmentId);
        model.addAttribute("academicDays", TimetableService.ACADEMIC_DAYS);
        return "admin/workload";
    }

    private void populateTimetableRefs(Model model) {
        model.addAttribute("departments", academicService.getActiveDepartments());
        model.addAttribute("courses", academicService.getActiveCourses());
        model.addAttribute("facultyList", userService.getActiveFaculty());
        model.addAttribute("classrooms", academicService.getActiveClassrooms());
        model.addAttribute("cohorts", academicService.getActiveCohorts());
        model.addAttribute("academicDays", TimetableService.ACADEMIC_DAYS);
        model.addAttribute("statuses", TimetableStatus.values());
    }
}
