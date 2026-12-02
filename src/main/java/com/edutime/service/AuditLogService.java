package com.edutime.service;

import com.edutime.entity.AuditLog;
import com.edutime.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(String actorEmail, String actorRole, String action,
                       String entityType, Long entityId, String details) {
        AuditLog log = new AuditLog();
        log.setActorEmail(actorEmail != null ? actorEmail : "SYSTEM");
        log.setActorRole(actorRole != null ? actorRole : "SYSTEM");
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details != null && details.length() > 800 ? details.substring(0, 800) : details);
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getRecentActivity() {
        return auditLogRepository.findTop15ByOrderByCreatedAtDesc();
    }
}
