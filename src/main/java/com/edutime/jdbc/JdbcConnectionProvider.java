package com.edutime.jdbc;

import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Provides pure JDBC connections backed by the configured DataSource (HikariCP -> MySQL 8 / H2),
 * as well as standalone DriverManager connectivity and DatabaseMetaData inspection.
 */
@Component
public class JdbcConnectionProvider {

    private final DataSource dataSource;

    public JdbcConnectionProvider(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    /**
     * Explicit DriverManager-based JDBC connection helper for standalone scripts or CLI utilities.
     */
    public Connection openStandaloneConnection(String jdbcUrl, String username, String password) throws SQLException {
        return DriverManager.getConnection(jdbcUrl, username, password);
    }

    public Map<String, String> getDatabaseMetadataSummary() {
        Map<String, String> meta = new LinkedHashMap<>();
        try (Connection conn = getConnection()) {
            DatabaseMetaData dbMeta = conn.getMetaData();
            meta.put("databaseProduct", dbMeta.getDatabaseProductName());
            meta.put("databaseVersion", dbMeta.getDatabaseProductVersion());
            meta.put("jdbcDriver", dbMeta.getDriverName() + " " + dbMeta.getDriverVersion());
            meta.put("connectionValid", String.valueOf(conn.isValid(2)));
        } catch (SQLException ex) {
            throw new JdbcDatabaseException("Failed to inspect JDBC database metadata", ex);
        }
        return meta;
    }
}
