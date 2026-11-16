package com.medichannel.api.seeders;

import com.medichannel.api.entities.Admin;
import com.medichannel.api.entities.Role;
import com.medichannel.api.entities.User;
import com.medichannel.api.repositories.AdminRepository;
import com.medichannel.api.repositories.RoleRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.crypto.AesGcmService;
import com.medichannel.api.security.crypto.HmacService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
@Order(100)
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final String BOOTSTRAP_PHONE = "0700000000";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final AesGcmService aesGcmService;
    private final HmacService hmacService;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrap(
            UserRepository userRepository,
            RoleRepository roleRepository,
            AdminRepository adminRepository,
            PasswordEncoder passwordEncoder,
            AesGcmService aesGcmService,
            HmacService hmacService,
            @Value("${medichannel.admin.email:}") String adminEmail,
            @Value("${medichannel.admin.password:}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.aesGcmService = aesGcmService;
        this.hmacService = hmacService;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        backfillMissingAdminProfiles();

        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.info("Admin bootstrap skipped (ADMIN_EMAIL / ADMIN_PASSWORD not set)");
            return;
        }
        if (userRepository.existsByRoleName("ADMIN")) {
            log.debug("Admin user already exists; bootstrap skipped");
            return;
        }

        Role adminRole = roleRepository.findByNameWithPermissions("ADMIN")
                .orElseThrow(() -> new IllegalStateException("ADMIN role is not seeded"));

        String normalisedEmail = adminEmail.trim().toLowerCase();
        User adminUser = User.builder()
                .emailEnc(aesGcmService.encrypt(normalisedEmail))
                .emailHash(hmacService.hashEmail(normalisedEmail))
                .passwordHash(passwordEncoder.encode(adminPassword))
                .fullNameEnc(aesGcmService.encrypt("System Admin"))
                .active(true)
                .mustChangePassword(false)
                .roles(Set.of(adminRole))
                .build();
        userRepository.save(adminUser);

        adminRepository.save(Admin.builder()
                .user(adminUser)
                .phoneEnc(aesGcmService.encrypt(BOOTSTRAP_PHONE))
                .designation("System Administrator")
                .build());

        log.info("Bootstrapped initial ADMIN user");
    }

    private void backfillMissingAdminProfiles() {
        for (User user : userRepository.findAllByRoleName("ADMIN")) {
            if (!adminRepository.existsByUserId(user.getId())) {
                adminRepository.save(Admin.builder()
                        .user(user)
                        .phoneEnc(aesGcmService.encrypt(BOOTSTRAP_PHONE))
                        .designation("System Administrator")
                        .build());
                log.info("Backfilled admins profile for userId={}", user.getId());
            }
        }
    }
}
