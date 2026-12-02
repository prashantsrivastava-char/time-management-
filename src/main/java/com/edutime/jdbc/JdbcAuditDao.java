package com.edutime.jdbc;

import com.edutime.service.concurrency.AsyncTelemetryAndTaskService;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * Demonstrates explicit JDBC transaction management (setAutoCommit(false), commit, rollback)
 * using PreparedStatement for audit log persistence.
 */
@Repository
public class JdbcAuditDao {

    private final JdbcConnectionProvider connectionProvider;
    private final AsyncTelemetryAndTaskService telemetryService;

    public JdbcAuditDao(JdbcConnectionProvider connectionProvider,
                        AsyncTelemetryAndTaskService telemetryService) {
        this.connectionProvider = connectionProvider;
        this.telemetryService = telemetryService;
    }

    public void insertAuditRecordWithExplicitTx(String actorEmail, String actorRole,
                                                String action, String entityType,
                                                Long entityId, String details) {
        String sql = """
                INSERT INTO audit_logs (actor_email, actor_role, action, entity_type, entity_id, details, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        Connection conn = null;
        boolean originalAutoCommit = true;
        try {
            conn = connectionProvider.getConnection();
            originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, actorEmail);
                ps.setString(2, actorRole);
                ps.setString(3, action);
                ps.setString(4, entityType);
                if (entityId != null) {
                    ps.setLong(5, entityId);
                } else {
                    ps.setNull(5, java.sql.Types.BIGINT);
                }
                ps.setString(6, details);
                ps.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now()));
                ps.executeUpdate();
            }

            conn.commit();
            telemetryService.recordJdbcQuery();
        } catch (SQLException ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException suppressed) {
                    ex.addSuppressed(suppressed);
                }
            }
            throw new JdbcDatabaseException("JDBC audit insert transaction failed and was rolled back", ex);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(originalAutoCommit);
                    conn.close();
                } catch (SQLException ignored) {
                    // Connection close failure on cleanup is non-fatal
                }
            }
        }
    }
}
