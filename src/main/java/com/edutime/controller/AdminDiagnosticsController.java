package com.edutime.controller;

import com.edutime.jdbc.JdbcAnalyticsDao;
import com.edutime.jdbc.JdbcAuditDao;
import com.edutime.jdbc.JdbcConnectionProvider;
import com.edutime.security.CustomUserDetails;
import com.edutime.service.concurrency.AsyncTelemetryAndTaskService;
import com.edutime.service.concurrency.SchedulingLockManager;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.concurrent.TimeUnit;

@Controller
@RequestMapping("/admin/diagnostics")
public class AdminDiagnosticsController {

    private final JdbcConnectionProvider jdbcConnectionProvider;
    private final JdbcAnalyticsDao jdbcAnalyticsDao;
    private final JdbcAuditDao jdbcAuditDao;
    private final SchedulingLockManager lockManager;
    private final AsyncTelemetryAndTaskService telemetryService;

    public AdminDiagnosticsController(JdbcConnectionProvider jdbcConnectionProvider,
                                      JdbcAnalyticsDao jdbcAnalyticsDao,
                                      JdbcAuditDao jdbcAuditDao,
                                      SchedulingLockManager lockManager,
                                      AsyncTelemetryAndTaskService telemetryService) {
        this.jdbcConnectionProvider = jdbcConnectionProvider;
        this.jdbcAnalyticsDao = jdbcAnalyticsDao;
        this.jdbcAuditDao = jdbcAuditDao;
        this.lockManager = lockManager;
        this.telemetryService = telemetryService;
    }

    @GetMapping
    public String diagnostics(Model model) {
        model.addAttribute("activeNav", "diagnostics");
        model.addAttribute("dbMeta", jdbcConnectionProvider.getDatabaseMetadataSummary());
        model.addAttribute("deptAnalytics", jdbcAnalyticsDao.fetchDepartmentAnalytics());
        model.addAttribute("roomUtilization", jdbcAnalyticsDao.fetchClassroomUtilization());
        model.addAttribute("tableCounts", jdbcAnalyticsDao.fetchTableRowCounts());
        model.addAttribute("lockManager", lockManager);
        model.addAttribute("telemetry", telemetryService);
        model.addAttribute("recentThreadEvents", telemetryService.getRecentEventsSnapshot());
        return "admin/diagnostics";
    }

    @PostMapping("/run-async-task")
    public String runAsyncDiagnosticTask(@AuthenticationPrincipal CustomUserDetails actor,
                                         RedirectAttributes redirectAttributes) {
        try {
            String result = telemetryService.runAsyncHealthTask("JDBC & Concurrency Diagnostic")
                    .get(5, TimeUnit.SECONDS);
            jdbcAuditDao.insertAuditRecordWithExplicitTx(
                    actor.getEmail(), actor.getRole().name(),
                    "JDBC_DIAGNOSTIC_CHECK", "System", null, result);
            redirectAttributes.addFlashAttribute("successMessage", result);
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Diagnostic task failed: " + ex.getMessage());
        }
        return "redirect:/admin/diagnostics";
    }
}
