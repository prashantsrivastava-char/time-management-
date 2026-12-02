package com.edutime.servlet;

import com.edutime.jdbc.JdbcAnalyticsDao;
import com.edutime.jdbc.JdbcConnectionProvider;
import com.edutime.service.concurrency.AsyncTelemetryAndTaskService;
import com.edutime.service.concurrency.SchedulingLockManager;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;

/**
 * Jakarta HttpServlet providing live JDBC metadata, table row counts,
 * and multithreading lock/telemetry diagnostics for Administrators.
 */
public class SystemDiagnosticsServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(SystemDiagnosticsServlet.class);

    private final JdbcConnectionProvider jdbcConnectionProvider;
    private final JdbcAnalyticsDao jdbcAnalyticsDao;
    private final SchedulingLockManager lockManager;
    private final AsyncTelemetryAndTaskService telemetryService;

    public SystemDiagnosticsServlet(JdbcConnectionProvider jdbcConnectionProvider,
                                    JdbcAnalyticsDao jdbcAnalyticsDao,
                                    SchedulingLockManager lockManager,
                                    AsyncTelemetryAndTaskService telemetryService) {
        this.jdbcConnectionProvider = jdbcConnectionProvider;
        this.jdbcAnalyticsDao = jdbcAnalyticsDao;
        this.lockManager = lockManager;
        this.telemetryService = telemetryService;
    }

    @Override
    public void init() throws ServletException {
        log.info("Initialized SystemDiagnosticsServlet");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        telemetryService.recordServletRequest();

        Map<String, String> dbMeta = jdbcConnectionProvider.getDatabaseMetadataSummary();
        Map<String, Long> tableCounts = jdbcAnalyticsDao.fetchTableRowCounts();

        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json");
        PrintWriter out = resp.getWriter();

        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"servletName\": \"SystemDiagnosticsServlet\",\n");
        json.append("  \"database\": {\n");
        json.append("    \"product\": \"").append(esc(dbMeta.get("databaseProduct"))).append("\",\n");
        json.append("    \"version\": \"").append(esc(dbMeta.get("databaseVersion"))).append("\",\n");
        json.append("    \"driver\": \"").append(esc(dbMeta.get("jdbcDriver"))).append("\",\n");
        json.append("    \"connectionValid\": ").append(Boolean.parseBoolean(dbMeta.get("connectionValid"))).append("\n");
        json.append("  },\n");
        json.append("  \"concurrency\": {\n");
        json.append("    \"lockAcquisitions\": ").append(lockManager.getTotalLockAcquisitions()).append(",\n");
        json.append("    \"concurrentSavesCompleted\": ").append(lockManager.getTotalConcurrentSaves()).append(",\n");
        json.append("    \"activeDayLockBuckets\": ").append(lockManager.getActiveLockBuckets()).append(",\n");
        json.append("    \"conflictChecksRun\": ").append(telemetryService.getConflictChecksRun()).append(",\n");
        json.append("    \"conflictsBlocked\": ").append(telemetryService.getConflictsBlocked()).append(",\n");
        json.append("    \"jdbcQueriesExecuted\": ").append(telemetryService.getJdbcQueriesExecuted()).append(",\n");
        json.append("    \"servletRequestsServed\": ").append(telemetryService.getServletRequestsServed()).append("\n");
        json.append("  },\n");
        json.append("  \"tableRowCounts\": {");
        int i = 0;
        for (Map.Entry<String, Long> e : tableCounts.entrySet()) {
            if (i++ > 0) {
                json.append(',');
            }
            json.append("\"").append(esc(e.getKey())).append("\":").append(e.getValue());
        }
        json.append("}\n}");

        out.write(json.toString());
        out.flush();
    }

    @Override
    public void destroy() {
        log.info("Destroyed SystemDiagnosticsServlet");
    }

    private String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
