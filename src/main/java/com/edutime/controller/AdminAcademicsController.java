package com.edutime.controller;

import com.edutime.dto.ClassroomFormDto;
import com.edutime.dto.CohortFormDto;
import com.edutime.dto.CourseFormDto;
import com.edutime.dto.DepartmentFormDto;
import com.edutime.entity.enums.RoomType;
import com.edutime.exception.BusinessValidationException;
import com.edutime.security.CustomUserDetails;
import com.edutime.service.AcademicStructureService;
import com.edutime.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminAcademicsController {

    private final AcademicStructureService academicService;
    private final UserService userService;

    public AdminAcademicsController(AcademicStructureService academicService, UserService userService) {
        this.academicService = academicService;
        this.userService = userService;
    }

    // --- Departments ---

    @GetMapping("/departments")
    public String departments(Model model) {
        model.addAttribute("activeNav", "departments");
        model.addAttribute("departments", academicService.getAllDepartments());
        if (!model.containsAttribute("departmentForm")) {
            model.addAttribute("departmentForm", new DepartmentFormDto());
        }
        return "admin/departments";
    }

    @PostMapping("/departments")
    public String saveDepartment(@Valid @ModelAttribute("departmentForm") DepartmentFormDto form,
                                 BindingResult bindingResult,
                                 @AuthenticationPrincipal CustomUserDetails actor,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "departments");
            model.addAttribute("departments", academicService.getAllDepartments());
            return "admin/departments";
        }
        try {
            academicService.saveDepartment(form, actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage", "Department saved successfully.");
            return "redirect:/admin/departments";
        } catch (BusinessValidationException ex) {
            model.addAttribute("activeNav", "departments");
            model.addAttribute("departments", academicService.getAllDepartments());
            model.addAttribute("errorMessage", ex.getMessage());
            return "admin/departments";
        }
    }

    // --- Courses ---

    @GetMapping("/courses")
    public String courses(@RequestParam(required = false) Long departmentId,
                          @RequestParam(required = false) String keyword,
                          Model model) {
        model.addAttribute("activeNav", "courses");
        model.addAttribute("courses", academicService.searchCourses(departmentId, keyword));
        model.addAttribute("departments", academicService.getActiveDepartments());
        model.addAttribute("selectedDepartmentId", departmentId);
        model.addAttribute("keyword", keyword);
        if (!model.containsAttribute("courseForm")) {
            model.addAttribute("courseForm", new CourseFormDto());
        }
        return "admin/courses";
    }

    @PostMapping("/courses")
    public String saveCourse(@Valid @ModelAttribute("courseForm") CourseFormDto form,
                             BindingResult bindingResult,
                             @AuthenticationPrincipal CustomUserDetails actor,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "courses");
            model.addAttribute("courses", academicService.searchCourses(null, null));
            model.addAttribute("departments", academicService.getActiveDepartments());
            return "admin/courses";
        }
        try {
            academicService.saveCourse(form, actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage", "Course saved successfully.");
            return "redirect:/admin/courses";
        } catch (BusinessValidationException ex) {
            model.addAttribute("activeNav", "courses");
            model.addAttribute("courses", academicService.searchCourses(null, null));
            model.addAttribute("departments", academicService.getActiveDepartments());
            model.addAttribute("errorMessage", ex.getMessage());
            return "admin/courses";
        }
    }

    // --- Classrooms & Cohorts ---

    @GetMapping("/classrooms")
    public String classrooms(Model model) {
        model.addAttribute("activeNav", "classrooms");
        model.addAttribute("classrooms", academicService.getAllClassrooms());
        model.addAttribute("cohorts", academicService.getAllCohorts());
        model.addAttribute("departments", academicService.getActiveDepartments());
        model.addAttribute("roomTypes", RoomType.values());
        if (!model.containsAttribute("classroomForm")) {
            model.addAttribute("classroomForm", new ClassroomFormDto());
        }
        if (!model.containsAttribute("cohortForm")) {
            model.addAttribute("cohortForm", new CohortFormDto());
        }
        return "admin/classrooms";
    }

    @PostMapping("/classrooms")
    public String saveClassroom(@Valid @ModelAttribute("classroomForm") ClassroomFormDto form,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal CustomUserDetails actor,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "classrooms");
            model.addAttribute("classrooms", academicService.getAllClassrooms());
            model.addAttribute("cohorts", academicService.getAllCohorts());
            model.addAttribute("departments", academicService.getActiveDepartments());
            model.addAttribute("roomTypes", RoomType.values());
            model.addAttribute("cohortForm", new CohortFormDto());
            return "admin/classrooms";
        }
        try {
            academicService.saveClassroom(form, actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage", "Classroom saved successfully.");
            return "redirect:/admin/classrooms";
        } catch (BusinessValidationException ex) {
            model.addAttribute("activeNav", "classrooms");
            model.addAttribute("classrooms", academicService.getAllClassrooms());
            model.addAttribute("cohorts", academicService.getAllCohorts());
            model.addAttribute("departments", academicService.getActiveDepartments());
            model.addAttribute("roomTypes", RoomType.values());
            model.addAttribute("cohortForm", new CohortFormDto());
            model.addAttribute("errorMessage", ex.getMessage());
            return "admin/classrooms";
        }
    }

    @PostMapping("/cohorts")
    public String saveCohort(@Valid @ModelAttribute("cohortForm") CohortFormDto form,
                             BindingResult bindingResult,
                             @AuthenticationPrincipal CustomUserDetails actor,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "classrooms");
            model.addAttribute("classrooms", academicService.getAllClassrooms());
            model.addAttribute("cohorts", academicService.getAllCohorts());
            model.addAttribute("departments", academicService.getActiveDepartments());
            model.addAttribute("roomTypes", RoomType.values());
            model.addAttribute("classroomForm", new ClassroomFormDto());
            return "admin/classrooms";
        }
        try {
            academicService.saveCohort(form, actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage", "Student cohort saved successfully.");
            return "redirect:/admin/classrooms";
        } catch (BusinessValidationException ex) {
            model.addAttribute("activeNav", "classrooms");
            model.addAttribute("classrooms", academicService.getAllClassrooms());
            model.addAttribute("cohorts", academicService.getAllCohorts());
            model.addAttribute("departments", academicService.getActiveDepartments());
            model.addAttribute("roomTypes", RoomType.values());
            model.addAttribute("classroomForm", new ClassroomFormDto());
            model.addAttribute("errorMessage", ex.getMessage());
            return "admin/classrooms";
        }
    }

    // --- Faculty Assignments & Student Enrollments ---

    @GetMapping("/assignments")
    public String assignments(Model model) {
        model.addAttribute("activeNav", "assignments");
        model.addAttribute("facultyAssignments", academicService.getAllFacultyAssignments());
        model.addAttribute("studentEnrollments", academicService.getAllStudentEnrollments());
        model.addAttribute("facultyList", userService.getActiveFaculty());
        model.addAttribute("studentList", userService.getActiveStudents());
        model.addAttribute("courses", academicService.getActiveCourses());
        return "admin/assignments";
    }

    @PostMapping("/assignments/faculty")
    public String assignFaculty(@RequestParam Long facultyId,
                                @RequestParam Long courseId,
                                @AuthenticationPrincipal CustomUserDetails actor,
                                RedirectAttributes redirectAttributes) {
        try {
            academicService.assignFacultyToCourse(facultyId, courseId, actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage", "Faculty assigned to course successfully.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/assignments";
    }

    @PostMapping("/assignments/faculty/{id}/toggle")
    public String toggleFacultyAssignment(@PathVariable Long id,
                                          @AuthenticationPrincipal CustomUserDetails actor,
                                          RedirectAttributes redirectAttributes) {
        academicService.toggleFacultyAssignment(id, actor.getEmail(), actor.getRole().name());
        redirectAttributes.addFlashAttribute("successMessage", "Faculty assignment status updated.");
        return "redirect:/admin/assignments";
    }

    @PostMapping("/assignments/enrollments")
    public String enrollStudent(@RequestParam Long studentId,
                                @RequestParam Long courseId,
                                @AuthenticationPrincipal CustomUserDetails actor,
                                RedirectAttributes redirectAttributes) {
        try {
            academicService.enrollStudentInCourse(studentId, courseId, actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage", "Student enrolled in course successfully.");
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/assignments";
    }

    @PostMapping("/assignments/enrollments/{id}/toggle")
    public String toggleStudentEnrollment(@PathVariable Long id,
                                          @AuthenticationPrincipal CustomUserDetails actor,
                                          RedirectAttributes redirectAttributes) {
        academicService.toggleStudentEnrollment(id, actor.getEmail(), actor.getRole().name());
        redirectAttributes.addFlashAttribute("successMessage", "Student enrollment status updated.");
        return "redirect:/admin/assignments";
    }
}
