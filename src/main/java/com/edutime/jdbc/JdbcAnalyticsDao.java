package com.edutime.jdbc;

import com.edutime.service.concurrency.AsyncTelemetryAndTaskService;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure JDBC DAO executing parameterized SQL analytics queries directly via Connection,
 * PreparedStatement, and ResultSet.
 */
@Repository
public class JdbcAnalyticsDao {

    private static final List<String> MONITORED_TABLES = List.of(
            "departments", "courses", "classrooms", "cohorts",
            "users", "timetable_entries", "class_sessions", "attendance_records", "audit_logs"
    );

    private final JdbcConnectionProvider connectionProvider;
    private final AsyncTelemetryAndTaskService telemetryService;

    public JdbcAnalyticsDao(JdbcConnectionProvider connectionProvider,
                            AsyncTelemetryAndTaskService telemetryService) {
        this.connectionProvider = connectionProvider;
        this.telemetryService = telemetryService;
    }

    public List<DepartmentJdbcSummary> fetchDepartmentAnalytics() {
        String sql = """
                SELECT d.code,
                       d.name,
                       COUNT(DISTINCT CASE WHEN c.active = TRUE THEN c.id END) AS course_cnt,
                       COUNT(DISTINCT CASE WHEN tt.status = 'ACTIVE' THEN tt.id END) AS tt_cnt,
                       COUNT(ar.id) AS attendance_cnt
                FROM departments d
                LEFT JOIN courses c ON c.department_id = d.id
                LEFT JOIN timetable_entries tt ON tt.course_id = c.id
                LEFT JOIN class_sessions cs ON cs.timetable_entry_id = tt.id
                LEFT JOIN attendance_records ar ON ar.class_session_id = cs.id
                WHERE d.active = TRUE
                GROUP BY d.id, d.code, d.name
                ORDER BY d.code ASC
                """;

        List<DepartmentJdbcSummary> results = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            telemetryService.recordJdbcQuery();
            while (rs.next()) {
                results.add(new DepartmentJdbcSummary(
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getLong("course_cnt"),
                        rs.getLong("tt_cnt"),
                        rs.getLong("attendance_cnt")
                ));
            }
        } catch (SQLException ex) {
            throw new JdbcDatabaseException("Failed to load department analytics via JDBC", ex);
        }
        return results;
    }

    public List<ClassroomUtilizationRow> fetchClassroomUtilization() {
        String sql = """
                SELECT cl.room_code,
                       cl.building,
                       cl.capacity,
                       COUNT(CASE WHEN tt.status = 'ACTIVE' THEN tt.id END) AS scheduled_cnt
                FROM classrooms cl
                LEFT JOIN timetable_entries tt ON tt.classroom_id = cl.id
                WHERE cl.active = TRUE
                GROUP BY cl.id, cl.room_code, cl.building, cl.capacity
                ORDER BY scheduled_cnt DESC, cl.room_code ASC
                """;

        List<ClassroomUtilizationRow> rows = new ArrayList<>();
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            telemetryService.recordJdbcQuery();
            while (rs.next()) {
                rows.add(new ClassroomUtilizationRow(
                        rs.getString("room_code"),
                        rs.getString("building"),
                        rs.getInt("capacity"),
                        rs.getLong("scheduled_cnt")
                ));
            }
        } catch (SQLException ex) {
            throw new JdbcDatabaseException("Failed to load classroom utilization via JDBC", ex);
        }
        return rows;
    }

    public Map<String, Long> fetchTableRowCounts() {
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection conn = connectionProvider.getConnection()) {
            for (String table : MONITORED_TABLES) {
                // Table names are drawn strictly from the static MONITORED_TABLES whitelist
                String sql = "SELECT COUNT(*) AS cnt FROM " + table;
                try (PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    telemetryService.recordJdbcQuery();
                    if (rs.next()) {
                        counts.put(table, rs.getLong("cnt"));
                    }
                }
            }
        } catch (SQLException ex) {
            throw new JdbcDatabaseException("Failed to fetch table row counts via JDBC", ex);
        }
        return counts;
    }
}
