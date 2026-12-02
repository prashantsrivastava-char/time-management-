package com.edutime.config;

import com.edutime.entity.User;
import com.edutime.entity.enums.Role;
import com.edutime.repository.UserRepository;
import com.edutime.service.AuditLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Safely initializes the first administrator account from explicit environment variables
 * when no ADMIN exists in the database. Never creates an undocumented default password.
 */
@Component
@Order(1)
public class BootstrapInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;
    private final AuditLogService auditLogService;

    public BootstrapInitializer(UserRepository userRepository,
                                PasswordEncoder passwordEncoder,
                                AppProperties appProperties,
                                AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }

        String email = appProperties.getBootstrap().getAdminEmail();
        String password = appProperties.getBootstrap().getAdminPassword();
        String name = appProperties.getBootstrap().getAdminName();

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            if (!appProperties.getDemo().isEnabled()) {
                log.warn("No ADMIN account exists and APP_BOOTSTRAP_ADMIN_EMAIL / APP_BOOTSTRAP_ADMIN_PASSWORD are not set. "
                        + "Set both environment variables before startup to safely create the initial administrator.");
            }
            return;
        }

        if (password.length() < 8) {
            log.error("Bootstrap admin password must be at least 8 characters. Initial admin was not created.");
            return;
        }

        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            log.warn("Cannot bootstrap initial admin: email {} already exists.", normalizedEmail);
            return;
        }

        User admin = new User();
        admin.setInstitutionalId("ADM-001");
        admin.setFullName((name == null || name.isBlank()) ? "System Administrator" : name.trim());
        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        admin.setDesignation("Institutional Administrator");
        admin.setActive(true);

        User saved = userRepository.save(admin);
        auditLogService.record(saved.getEmail(), Role.ADMIN.name(), "BOOTSTRAP_ADMIN", "User", saved.getId(),
                "Initialized first administrator account via environment configuration.");
        log.info("Initialized first administrator account for {}", normalizedEmail);
    }
}
