package com.edutime.controller;

import com.edutime.dto.AcademicActivityFormDto;
import com.edutime.entity.AcademicActivity;
import com.edutime.entity.enums.ActivityCategory;
import com.edutime.entity.enums.ActivityStatus;
import com.edutime.entity.enums.TargetAudience;
import com.edutime.exception.BusinessValidationException;
import com.edutime.security.CustomUserDetails;
import com.edutime.service.AcademicActivityService;
import com.edutime.service.AcademicStructureService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/activities")
public class AdminActivitiesController {

    private final AcademicActivityService activityService;
    private final AcademicStructureService academicService;

    public AdminActivitiesController(AcademicActivityService activityService,
                                     AcademicStructureService academicService) {
        this.activityService = activityService;
        this.academicService = academicService;
    }

    @GetMapping
    public String listActivities(Model model) {
        model.addAttribute("activeNav", "activities");
        model.addAttribute("activities", activityService.getAllForAdmin());
        return "admin/activities";
    }

    @GetMapping("/new")
    public String newActivityForm(Model model) {
        model.addAttribute("activeNav", "activities");
        model.addAttribute("activityForm", new AcademicActivityFormDto());
        model.addAttribute("isEdit", false);
        populateRefs(model);
        return "admin/activity-form";
    }

    @GetMapping("/{id}/edit")
    public String editActivityForm(@PathVariable Long id, Model model) {
        AcademicActivity activity = activityService.getById(id);
        model.addAttribute("activeNav", "activities");
        model.addAttribute("activityForm", activityService.toFormDto(activity));
        model.addAttribute("isEdit", true);
        populateRefs(model);
        return "admin/activity-form";
    }

    @PostMapping
    public String saveActivity(@Valid @ModelAttribute("activityForm") AcademicActivityFormDto form,
                               BindingResult bindingResult,
                               @AuthenticationPrincipal CustomUserDetails actor,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        boolean isEdit = form.getId() != null;
        if (bindingResult.hasErrors()) {
            model.addAttribute("activeNav", "activities");
            model.addAttribute("isEdit", isEdit);
            populateRefs(model);
            return "admin/activity-form";
        }
        try {
            activityService.saveActivity(form, actor.getId(), actor.getEmail(), actor.getRole().name());
            redirectAttributes.addFlashAttribute("successMessage",
                    isEdit ? "Academic activity updated." : "Academic activity saved.");
            return "redirect:/admin/activities";
        } catch (BusinessValidationException ex) {
            model.addAttribute("activeNav", "activities");
            model.addAttribute("isEdit", isEdit);
            model.addAttribute("errorMessage", ex.getMessage());
            populateRefs(model);
            return "admin/activity-form";
        }
    }

    @PostMapping("/{id}/archive")
    public String archiveActivity(@PathVariable Long id,
                                  @AuthenticationPrincipal CustomUserDetails actor,
                                  RedirectAttributes redirectAttributes) {
        activityService.archiveActivity(id, actor.getEmail(), actor.getRole().name());
        redirectAttributes.addFlashAttribute("successMessage", "Activity archived.");
        return "redirect:/admin/activities";
    }

    private void populateRefs(Model model) {
        model.addAttribute("categories", ActivityCategory.values());
        model.addAttribute("audiences", TargetAudience.values());
        model.addAttribute("statuses", ActivityStatus.values());
        model.addAttribute("departments", academicService.getActiveDepartments());
    }
}
