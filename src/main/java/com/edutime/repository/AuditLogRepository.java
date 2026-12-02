package com.edutime.repository;

import com.edutime.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop15ByOrderByCreatedAtDesc();
    List<AuditLog> findTop30ByOrderByCreatedAtDesc();
}
