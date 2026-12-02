package com.edutime.controller;

import com.edutime.dto.UserFormDto;
import com.edutime.entity.User;
import com.edutime.entity.enums.Role;
import com.edutime.exception.BusinessValidationException;
import com.edutime.security.CustomUserDetails;
import com.edutime.service.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminDashboardAndUsersController {

    private final DashboardAndReportService dashboardService;
    private final AcademicActivityService activityService;
    private final AuditLogService auditLogService;
    private final UserService userService;
    private final AcademicStructureService academicService;

    public AdminDashboardAndUsersController(DashboardAndReportService dashboardService,
                                            AcademicActivityService activityService,
                                            AuditLogService auditLogService,
                                            UserService userService,
                                            AcademicStructureService academicService) {
        this.dashboardService = dashboardService;
        this.activityService = activityService;
        this.auditLogService = auditLogService;
        this.userService = userService;
        this.academicService = academicService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("stats", dashboardService.getAdminStats());
        model.addAttribute("upcomingActivities", activityService.getUpcomingPublishedForAdmin());
        model.addAttribute("recentAudits", auditLogService.getRecentActivity());
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String listUsers(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Role role,
                            @RequestParam(required = false) Long departmentId,
                            @RequestParam(required = false) Boolean active,
                            @RequestParam(defaultValue = "0") int page,
                            Model model) {
        Page<User> userPage = userService.searchUsers(
                keyword, role, departmentId, active,
                PageRequest.of(Math.max(page, 0), 10, Sort.by("fullName").ascending())
        );
        model.addAttribute("activeNav", "users");
        model.addAttribute("userPage", userPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedRole", role);
        model.addAttribute("selectedDepartmentId", departmentId);
        model.addAttribute("selectedActive", active);
        model.addAttribute("roles", Role.values());
        model.addAttribute("departments", academicService.getAllDepartments());
        return "admin/users";
    }

    @GetMapping("/users/new")
    public String newUserForm(Model model) {
        model.addAttribute("activeNav", "users");
        model.addAttribute("userForm", new UserFormDto());
        model.addAttribute("isEdit", false);
        populateUserFormRefs(model);
        return "admin/user-form";
    }

    @PostMapping("/users")
    public String createUser(@Valid @ModelAttribute("userForm") UserFormDto userForm,
                             BindingResult bindingResult,
                             @AuthenticationPrincipal CustomUserDetails actor,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (userForm.getPassword() == null || userForm.getPassword().isBlank()) {
            bindingResult.rejectValue("password", "password.required", "Password is required for a new user.");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "users");
            model.addAttribute("isEdit", false);
            populateUserFormRefs(model);
            return "admin/user-form";
        }
        try {
            userService.createUser(userForm, actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage", "User account created successfully.");
            return "redirect:/admin/users";
        } catch (BusinessValidationException ex) {
            model.addAttribute("activeNav", "users");
            model.addAttribute("isEdit", false);
            model.addAttribute("errorMessage", ex.getMessage());
            populateUserFormRefs(model);
            return "admin/user-form";
        }
    }

    @GetMapping("/users/{id}/edit")
    public String editUserForm(@PathVariable Long id, Model model) {
        User user = userService.getUserWithDetails(id);
        model.addAttribute("activeNav", "users");
        model.addAttribute("userForm", userService.toFormDto(user));
        model.addAttribute("isEdit", true);
        model.addAttribute("hasReferences", userService.hasHistoricalReferences(id));
        populateUserFormRefs(model);
        return "admin/user-form";
    }

    @PostMapping("/users/{id}")
    public String updateUser(@PathVariable Long id,
                             @Valid @ModelAttribute("userForm") UserFormDto userForm,
                             BindingResult bindingResult,
                             @AuthenticationPrincipal CustomUserDetails actor,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "users");
            model.addAttribute("isEdit", true);
            model.addAttribute("hasReferences", userService.hasHistoricalReferences(id));
            populateUserFormRefs(model);
            return "admin/user-form";
        }
        try {
            userService.updateUser(id, userForm, actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage", "User account updated successfully.");
            return "redirect:/admin/users";
        } catch (BusinessValidationException ex) {
            model.addAttribute("activeNav", "users");
            model.addAttribute("isEdit", true);
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("hasReferences", userService.hasHistoricalReferences(id));
            populateUserFormRefs(model);
            return "admin/user-form";
        }
    }

    @PostMapping("/users/{id}/toggle-status")
    public String toggleUserStatus(@PathVariable Long id,
                                   @AuthenticationPrincipal CustomUserDetails actor,
                                   RedirectAttributes redirectAttributes) {
        try {
            User updated = userService.toggleActiveStatus(id, actor.getId(), actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage",
                    updated.getFullName() + " has been " + (updated.isActive() ? "activated." : "deactivated."));
        } catch (BusinessValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    private void populateUserFormRefs(Model model) {
        model.addAttribute("roles", Role.values());
        model.addAttribute("departments", academicService.getActiveDepartments());
        model.addAttribute("cohorts", academicService.getActiveCohorts());
    }
}
