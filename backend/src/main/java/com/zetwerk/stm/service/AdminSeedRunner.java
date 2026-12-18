package com.zetwerk.stm.service;

import com.zetwerk.stm.domain.AppUser;
import com.zetwerk.stm.domain.UserRole;
import com.zetwerk.stm.repository.AppUserRepository;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminSeedRunner implements ApplicationRunner {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final String adminName;
    private final String adminEmail;
    private final String adminPassword;

    public AdminSeedRunner(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService,
            @Value("${app.auth.admin-name:StockFlow Administrator}") String adminName,
            @Value("${app.auth.admin-email:admin@gmail.com}") String adminEmail,
            @Value("${app.auth.admin-password}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.adminName = adminName;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(UserRole.ADMIN)) {
            return;
        }
        if (adminPassword == null
                || adminPassword.length() < 12
                || adminPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("ADMIN_PASSWORD must be between 12 and 72 UTF-8 bytes");
        }

        AppUser admin = new AppUser();
        admin.setName(adminName.trim());
        admin.setEmail(adminEmail.trim().toLowerCase(java.util.Locale.ROOT));
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRole(UserRole.ADMIN);
        admin.setActive(true);
        admin = userRepository.saveAndFlush(admin);

        auditService.record(
                null,
                "ADMIN_SEEDED",
                "USER",
                admin.getId(),
                "Initial administrator account created from application configuration");
    }
}
