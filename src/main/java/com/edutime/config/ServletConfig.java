package com.edutime.config;

import com.edutime.core.export.IcalTimetableExporter;
import com.edutime.jdbc.JdbcAnalyticsDao;
import com.edutime.jdbc.JdbcConnectionProvider;
import com.edutime.service.TimetableService;
import com.edutime.service.concurrency.AsyncTelemetryAndTaskService;
import com.edutime.service.concurrency.SchedulingLockManager;
import com.edutime.servlet.SystemDiagnosticsServlet;
import com.edutime.servlet.TimetableFeedServlet;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ServletConfig {

    @Bean
    public ServletRegistrationBean<SystemDiagnosticsServlet> systemDiagnosticsServletRegistration(
            JdbcConnectionProvider jdbcConnectionProvider,
            JdbcAnalyticsDao jdbcAnalyticsDao,
            SchedulingLockManager lockManager,
            AsyncTelemetryAndTaskService telemetryService) {
        ServletRegistrationBean<SystemDiagnosticsServlet> bean = new ServletRegistrationBean<>(
                new SystemDiagnosticsServlet(jdbcConnectionProvider, jdbcAnalyticsDao, lockManager, telemetryService),
                "/servlet/system-diagnostics"
        );
        bean.setName("systemDiagnosticsServlet");
        return bean;
    }

    @Bean
    public ServletRegistrationBean<TimetableFeedServlet> timetableFeedServletRegistration(
            TimetableService timetableService,
            IcalTimetableExporter icalExporter,
            AsyncTelemetryAndTaskService telemetryService) {
        ServletRegistrationBean<TimetableFeedServlet> bean = new ServletRegistrationBean<>(
                new TimetableFeedServlet(timetableService, icalExporter, telemetryService),
                "/servlet/timetable-feed"
        );
        bean.setName("timetableFeedServlet");
        return bean;
    }
}
