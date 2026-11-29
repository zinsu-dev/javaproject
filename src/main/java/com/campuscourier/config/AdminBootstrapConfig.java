package com.campuscourier.config;

import com.campuscourier.admin.service.AdminService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Local-development bootstrap for the FIRST administrator account.
 *
 * Reads ADMIN_EMAIL / ADMIN_PASSWORD from the environment (never from
 * source code) and creates an ADMIN only when no admin exists yet.
 * When the variables are absent — the normal case — it logs guidance
 * and does nothing. Production should provision its first admin through
 * its own trusted process, not this convenience runner.
 */
@Configuration
public class AdminBootstrapConfig {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapConfig.class);

    @Bean
    public ApplicationRunner bootstrapAdmin(
            AdminService adminService,
            @Value("${ADMIN_EMAIL:}") String adminEmail,
            @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        return args -> {
            boolean created = adminService.bootstrapAdmin(adminEmail, adminPassword);
            if (created) {
                log.warn("Bootstrap ADMIN created for {}. Change the password immediately.", adminEmail);
            } else {
                log.info("Admin bootstrap skipped (set ADMIN_EMAIL/ADMIN_PASSWORD to create the first admin).");
            }
        };
    }
}
