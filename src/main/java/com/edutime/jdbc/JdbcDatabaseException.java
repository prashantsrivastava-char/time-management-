package com.edutime.jdbc;

public class JdbcDatabaseException extends RuntimeException {
    public JdbcDatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
