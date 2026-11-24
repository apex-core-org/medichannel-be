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

        seedPatients();
        seedDoctors();
        seedManagers();
        seedAdmins();

        log.info(
                "Demo users ready (password for all: {}): "
                        + "patient@ / patient2@ / patient3@medichannel.local, "
                        + "doctor@ / doctor2@medichannel.local, "
                        + "manager@ / manager2@medichannel.local, "
                        + "demo.admin@medichannel.local",
                DEMO_PASSWORD
        );
    }

    private void seedPatients() {
        seedPatient(
                "patient@medichannel.local",
                "Asha Perera",
                "199012345678",
                "1990-01-15",
                "FEMALE",
                "0771234567",
                "12 Galle Road, Colombo"
        );
        seedPatient(
                "patient2@medichannel.local",
                "Ruwan Jayasuriya",
                "198805152345",
                "1988-05-15",
                "MALE",
                "0772345678",
                "45 Kandy Road, Kandy"
        );
        seedPatient(
                "patient3@medichannel.local",
                "Nimali Fernando",
                "199503203456",
                "1995-03-20",
                "FEMALE",
                "0773456789",
                "8 Beach Road, Galle"
        );
    }

    private void seedPatient(
            String email,
            String fullName,
            String nic,
            String dob,
            String gender,
            String phone,
            String address
    ) {
        if (userRepository.existsByEmailHash(hmacService.hashEmail(email))) {
            return;
        }

        User user = createUser(email, fullName, "CUSTOMER", false);
        patientRepository.save(Patient.builder()
                .user(user)
                .nicEnc(aesGcmService.encrypt(nic))
                .nicHash(hmacService.hashNic(nic))
                .dobEnc(aesGcmService.encrypt(dob))
                .gender(gender)
                .phoneEnc(aesGcmService.encrypt(phone))
                .addressEnc(aesGcmService.encrypt(address))
                .build());
        log.info("Seeded CUSTOMER/patient {}", email);
    }

    private void seedDoctors() {
        Specialisation generalMedicine = specialisationRepository.findByNameIgnoreCase("General Medicine")
                .orElseThrow(() -> new IllegalStateException("General Medicine specialisation is not seeded"));
        Specialisation cardiology = specialisationRepository.findByNameIgnoreCase("Cardiology")
                .orElse(generalMedicine);

        seedDoctor(
                "doctor@medichannel.local",
                "Dr. Nimal Silva",
                generalMedicine,
                "SLMC-SEED-001",
                "MBBS, MD",
                "2500.00",
                "Demo general physician"
        );
        seedDoctor(
                "doctor2@medichannel.local",
                "Dr. Samanthi Perera",
                cardiology,
                "SLMC-SEED-002",
                "MBBS, MD (Cardiology)",
                "3500.00",
                "Demo cardiologist"
        );
    }

    private void seedDoctor(
            String email,
            String displayName,
            Specialisation specialisation,
            String slmc,
            String qualifications,
            String fee,
            String bio
    ) {
        if (userRepository.existsByEmailHash(hmacService.hashEmail(email))) {
            return;
        }

        User user = createUser(email, displayName, "DOCTOR", false);
        doctorRepository.save(Doctor.builder()
                .user(user)
                .specialisation(specialisation)
                .displayName(displayName)
                .slmcRegNumber(slmc)
                .qualifications(qualifications)
                .consultationFee(new BigDecimal(fee))
                .bio(bio)
                .active(true)
                .build());
        log.info("Seeded DOCTOR {}", email);
    }

    private void seedManagers() {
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

        seedManager("manager@medichannel.local", "Kamal Fernando", "0715556677", "Centre Manager");
        seedManager("manager2@medichannel.local", "Dilani Wickramasinghe", "0715556688", "Deputy Manager");
    }

    private void seedManager(String email, String fullName, String phone, String designation) {
        if (userRepository.existsByEmailHash(hmacService.hashEmail(email))) {
            return;
        }

        User user = createUser(email, fullName, "MANAGER", false);
        managerRepository.save(Manager.builder()
                .user(user)
                .phoneEnc(aesGcmService.encrypt(phone))
                .designation(designation)
                .build());
        log.info("Seeded MANAGER {}", email);
    }

    private void seedAdmins() {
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
