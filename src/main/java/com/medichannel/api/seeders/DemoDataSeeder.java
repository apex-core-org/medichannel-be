package com.medichannel.api.seeders;

import com.medichannel.api.entities.Admin;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.Manager;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.entities.Role;
import com.medichannel.api.entities.Specialisation;
import com.medichannel.api.entities.User;
import com.medichannel.api.repositories.AdminRepository;
import com.medichannel.api.repositories.DoctorRepository;
import com.medichannel.api.repositories.ManagerRepository;
import com.medichannel.api.repositories.PatientRepository;
import com.medichannel.api.repositories.RoleRepository;
import com.medichannel.api.repositories.SpecialisationRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.crypto.AesGcmService;
import com.medichannel.api.security.crypto.HmacService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Dev/demo accounts for every role. Enabled with {@code medichannel.seed.enabled=true}.
 * Shared password for all demo users: {@value #DEMO_PASSWORD}
 */
@Component
@Order(200)
@ConditionalOnProperty(prefix = "medichannel.seed", name = "enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    public static final String DEMO_PASSWORD = "Password1";

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AdminRepository adminRepository;
    private final ManagerRepository managerRepository;
    private final SpecialisationRepository specialisationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AesGcmService aesGcmService;
    private final HmacService hmacService;
    private final boolean enabled;

    public DemoDataSeeder(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            AdminRepository adminRepository,
            ManagerRepository managerRepository,
            SpecialisationRepository specialisationRepository,
            PasswordEncoder passwordEncoder,
            AesGcmService aesGcmService,
            HmacService hmacService,
            @Value("${medichannel.seed.enabled:false}") boolean enabled
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.adminRepository = adminRepository;
        this.managerRepository = managerRepository;
        this.specialisationRepository = specialisationRepository;
        this.passwordEncoder = passwordEncoder;
        this.aesGcmService = aesGcmService;
        this.hmacService = hmacService;
        this.enabled = enabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }

        seedPatient();
        seedDoctor();
        seedManager();
        seedAdmin();

        log.info(
                "Demo users ready (password for all: {}): patient@medichannel.local, "
                        + "doctor@medichannel.local, manager@medichannel.local, demo.admin@medichannel.local",
                DEMO_PASSWORD
        );
    }

    private void seedPatient() {
        String email = "patient@medichannel.local";
        if (userRepository.existsByEmailHash(hmacService.hashEmail(email))) {
            return;
        }

        User user = createUser(email, "Asha Perera", "CUSTOMER", false);
        patientRepository.save(Patient.builder()
                .user(user)
                .nicEnc(aesGcmService.encrypt("199012345678"))
                .nicHash(hmacService.hashNic("199012345678"))
                .dobEnc(aesGcmService.encrypt("1990-01-15"))
                .gender("FEMALE")
                .phoneEnc(aesGcmService.encrypt("0771234567"))
                .addressEnc(aesGcmService.encrypt("12 Galle Road, Colombo"))
                .build());
        log.info("Seeded CUSTOMER/patient {}", email);
    }

    private void seedDoctor() {
        String email = "doctor@medichannel.local";
        if (userRepository.existsByEmailHash(hmacService.hashEmail(email))) {
            return;
        }

        Specialisation specialisation = specialisationRepository.findByNameIgnoreCase("General Medicine")
                .orElseThrow(() -> new IllegalStateException("General Medicine specialisation is not seeded"));

        User user = createUser(email, "Dr. Nimal Silva", "DOCTOR", false);
        doctorRepository.save(Doctor.builder()
                .user(user)
                .specialisation(specialisation)
                .displayName("Dr. Nimal Silva")
                .slmcRegNumber("SLMC-SEED-001")
                .qualifications("MBBS, MD")
                .consultationFee(new BigDecimal("2500.00"))
                .bio("Demo general physician")
                .active(true)
                .build());
        log.info("Seeded DOCTOR {}", email);
    }

    private void seedManager() {
        for (User existing : userRepository.findAllByRoleName("MANAGER")) {
            if (!managerRepository.existsByUserId(existing.getId())) {
                managerRepository.save(Manager.builder()
                        .user(existing)
                        .phoneEnc(aesGcmService.encrypt("0715556677"))
                        .designation("Centre Manager")
                        .build());
                log.info("Backfilled managers profile for userId={}", existing.getId());
            }
        }

        String email = "manager@medichannel.local";
        if (userRepository.existsByEmailHash(hmacService.hashEmail(email))) {
            return;
        }

        User user = createUser(email, "Kamal Fernando", "MANAGER", false);
        managerRepository.save(Manager.builder()
                .user(user)
                .phoneEnc(aesGcmService.encrypt("0715556677"))
                .designation("Centre Manager")
                .build());
        log.info("Seeded MANAGER {}", email);
    }

    private void seedAdmin() {
        // Separate from bootstrap ADMIN (admin@medichannel.local) so demo password stays Password1
        String email = "demo.admin@medichannel.local";
        if (userRepository.existsByEmailHash(hmacService.hashEmail(email))) {
            return;
        }

        User user = createUser(email, "Demo Admin", "ADMIN", false);
        adminRepository.save(Admin.builder()
                .user(user)
                .phoneEnc(aesGcmService.encrypt("0712223344"))
                .designation("Demo IT Administrator")
                .build());
        log.info("Seeded ADMIN {}", email);
    }

    private User createUser(String email, String fullName, String roleName, boolean mustChangePassword) {
        Role role = roleRepository.findByNameWithPermissions(roleName)
                .orElseThrow(() -> new IllegalStateException(roleName + " role is not seeded"));

        String normalisedEmail = email.trim().toLowerCase();
        User user = User.builder()
                .emailEnc(aesGcmService.encrypt(normalisedEmail))
                .emailHash(hmacService.hashEmail(normalisedEmail))
                .passwordHash(passwordEncoder.encode(DEMO_PASSWORD))
                .fullNameEnc(aesGcmService.encrypt(fullName))
                .active(true)
                .mustChangePassword(mustChangePassword)
                .roles(Set.of(role))
                .build();
        return userRepository.save(user);
    }
}
