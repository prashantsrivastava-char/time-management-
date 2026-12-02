package com.edutime.controller;

import com.edutime.config.AppProperties;
import com.edutime.security.CustomUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthAndNavigationController {

    private final AppProperties appProperties;

    public AuthAndNavigationController(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @GetMapping("/")
    public String root(@AuthenticationPrincipal CustomUserDetails user) {
        if (user != null) {
            return "redirect:/dashboard";
        }
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        if (user != null) {
            return "redirect:/dashboard";
        }
        model.addAttribute("devDemoEnabled", appProperties.getDemo().isEnabled());
        return "auth/login";
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user) {
        if (user == null) {
            return "redirect:/login";
        }
        return switch (user.getRole()) {
            case ADMIN -> "redirect:/admin/dashboard";
            case FACULTY -> "redirect:/faculty/dashboard";
            case STUDENT -> "redirect:/student/dashboard";
        };
    }

    @GetMapping("/error/403")
    public String accessDenied(Model model) {
        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Access Denied");
        model.addAttribute("errorMessage", "You are not authorized to view this page or perform this action.");
        return "error/error";
    }
}
