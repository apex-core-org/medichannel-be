package com.medichannel.api.seeders;

import com.medichannel.api.entities.Admin;
import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.ChannelSession;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.Manager;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.entities.Role;
import com.medichannel.api.entities.Room;
import com.medichannel.api.entities.Specialisation;
import com.medichannel.api.entities.User;
import com.medichannel.api.enums.AppointmentStatus;
import com.medichannel.api.enums.PaymentStatus;
import com.medichannel.api.enums.SessionStatus;
import com.medichannel.api.enums.SessionType;
import com.medichannel.api.repositories.AdminRepository;
import com.medichannel.api.repositories.AppointmentRepository;
import com.medichannel.api.repositories.ChannelSessionRepository;
import com.medichannel.api.repositories.DoctorRepository;
import com.medichannel.api.repositories.ManagerRepository;
import com.medichannel.api.repositories.PatientRepository;
import com.medichannel.api.repositories.RoleRepository;
import com.medichannel.api.repositories.RoomRepository;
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

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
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
    private static final int SESSIONS_PER_TYPE = 5;
    private static final int[] PHYSICAL_DAY_OFFSETS = {-4, -2, 0, 2, 4};
    private static final int[] ONLINE_DAY_OFFSETS = {-3, -1, 1, 3, 5};

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AdminRepository adminRepository;
    private final ManagerRepository managerRepository;
    private final SpecialisationRepository specialisationRepository;
    private final RoomRepository roomRepository;
    private final ChannelSessionRepository channelSessionRepository;
    private final AppointmentRepository appointmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AesGcmService aesGcmService;
    private final HmacService hmacService;
    private final boolean enabled;

    @PersistenceContext
    private EntityManager entityManager;

    public DemoDataSeeder(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            AdminRepository adminRepository,
            ManagerRepository managerRepository,
            SpecialisationRepository specialisationRepository,
            RoomRepository roomRepository,
            ChannelSessionRepository channelSessionRepository,
            AppointmentRepository appointmentRepository,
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
        this.roomRepository = roomRepository;
        this.channelSessionRepository = channelSessionRepository;
        this.appointmentRepository = appointmentRepository;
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
        seedSessionsAndAppointments();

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
                .phoneHash(hmacService.hashPhone(phone))
                .addressEnc(aesGcmService.encrypt(address))
                .build());
        log.info("Seeded CUSTOMER/patient {}", email);
    }

    private void seedDoctors() {
        Specialisation generalMedicine = specialisationRepository.findByNameIgnoreCase("General Medicine")
                .orElseThrow(() -> new IllegalStateException("General Medicine specialisation is not seeded"));
        Specialisation cardiology = specialisationRepository.findByNameIgnoreCase("Cardiology")
                .orElse(generalMedicine);

        // Backfill profiles for DOCTOR accounts created without a doctors row.
        for (User existing : userRepository.findAllByRoleName("DOCTOR")) {
            if (!doctorRepository.existsByUserId(existing.getId())) {
                String slmc = "SLMC-BACKFILL-" + existing.getId();
                if (doctorRepository.existsBySlmcRegNumber(slmc)) {
                    slmc = "SLMC-BACKFILL-" + existing.getId() + "-" + System.currentTimeMillis();
                }
                doctorRepository.save(Doctor.builder()
                        .user(existing)
                        .specialisation(generalMedicine)
                        .displayName(existing.getFullNameEnc() != null
                                ? aesGcmService.decrypt(existing.getFullNameEnc())
                                : "Doctor " + existing.getId())
                        .slmcRegNumber(slmc)
                        .qualifications("MBBS")
                        .consultationFee(new BigDecimal("2500.00"))
                        .bio("Backfilled doctor profile")
                        .active(true)
                        .build());
                log.info("Backfilled doctors profile for userId={}", existing.getId());
            }
        }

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

    private void seedSessionsAndAppointments() {
        List<Doctor> doctors = List.of(
                        resolveDoctor("doctor@medichannel.local"),
                        resolveDoctor("doctor2@medichannel.local")
                ).stream()
                .filter(Objects::nonNull)
                .toList();

        if (doctors.isEmpty()) {
            log.warn("Skipping demo sessions: no demo doctors found");
            return;
        }

        User creator = resolveUser("manager@medichannel.local");
        List<Patient> patients = List.of(
                        resolvePatient("patient@medichannel.local"),
                        resolvePatient("patient2@medichannel.local"),
                        resolvePatient("patient3@medichannel.local")
                ).stream()
                .filter(Objects::nonNull)
                .toList();

        for (int index = 0; index < doctors.size(); index++) {
            Doctor doctor = doctors.get(index);
            seedDoctorSessions(doctor, index, creator != null ? creator : doctor.getUser(), patients);
        }
    }

    private void seedDoctorSessions(Doctor doctor, int doctorIndex, User creator, List<Patient> patients) {
        long physicalCount = channelSessionRepository.countByDoctor_IdAndSessionType(
                doctor.getId(), SessionType.PHYSICAL.name());
        long onlineCount = channelSessionRepository.countByDoctor_IdAndSessionType(
                doctor.getId(), SessionType.ONLINE.name());
        if (physicalCount >= SESSIONS_PER_TYPE && onlineCount >= SESSIONS_PER_TYPE) {
            return;
        }

        if (physicalCount > 0 || onlineCount > 0) {
            clearSessionsForDoctor(doctor.getId());
        }

        Room room = ensureSeedRoom(doctorIndex);
        LocalDate today = LocalDate.now();
        BigDecimal fee = doctor.getConsultationFee() != null
                ? doctor.getConsultationFee()
                : new BigDecimal("2500.00");

        List<ChannelSession> physicalSessions = new ArrayList<>();
        for (int offset : PHYSICAL_DAY_OFFSETS) {
            LocalDate date = today.plusDays(offset);
            physicalSessions.add(channelSessionRepository.save(ChannelSession.builder()
                    .doctor(doctor)
                    .room(room)
                    .sessionDate(date)
                    .startTime(LocalTime.of(9, 0))
                    .endTime(LocalTime.of(12, 0))
                    .sessionType(SessionType.PHYSICAL.name())
                    .maxPatients((short) 20)
                    .minutesPerPatient((short) 15)
                    .feeLkr(fee)
                    .status(statusForDate(date, today))
                    .delayMinutes((short) 0)
                    .lastNumberIssued((short) 0)
                    .nowServingNumber((short) 0)
                    .createdBy(creator)
                    .build()));
        }

        List<ChannelSession> onlineSessions = new ArrayList<>();
        for (int offset : ONLINE_DAY_OFFSETS) {
            LocalDate date = today.plusDays(offset);
            onlineSessions.add(channelSessionRepository.save(ChannelSession.builder()
                    .doctor(doctor)
                    .room(null)
                    .sessionDate(date)
                    .startTime(LocalTime.of(14, 0))
                    .endTime(LocalTime.of(17, 0))
                    .sessionType(SessionType.ONLINE.name())
                    .maxPatients((short) 15)
                    .minutesPerPatient((short) 15)
                    .feeLkr(fee)
                    .status(statusForDate(date, today))
                    .delayMinutes((short) 0)
                    .lastNumberIssued((short) 0)
                    .nowServingNumber((short) 0)
                    .createdBy(creator)
                    .build()));
        }

        seedSampleAppointments(physicalSessions, onlineSessions, patients, creator, today);

        log.info(
                "Seeded {} PHYSICAL + {} ONLINE demo sessions for doctorId={}",
                physicalSessions.size(),
                onlineSessions.size(),
                doctor.getId()
        );
    }

    private void seedSampleAppointments(
            List<ChannelSession> physicalSessions,
            List<ChannelSession> onlineSessions,
            List<Patient> patients,
            User creator,
            LocalDate today
    ) {
        if (patients.isEmpty()) {
            return;
        }

        ChannelSession todayPhysical = physicalSessions.stream()
                .filter(session -> today.equals(session.getSessionDate()))
                .findFirst()
                .orElse(null);
        if (todayPhysical != null && patients.size() >= 2) {
            seedAppointment(todayPhysical, patients.get(0), (short) 1, "Follow-up for fever", creator);
            seedAppointment(todayPhysical, patients.get(1), (short) 2, "Blood pressure check", creator);
            todayPhysical.setLastNumberIssued((short) 2);
            channelSessionRepository.save(todayPhysical);
        } else if (todayPhysical != null) {
            seedAppointment(todayPhysical, patients.get(0), (short) 1, "General check-up", creator);
            todayPhysical.setLastNumberIssued((short) 1);
            channelSessionRepository.save(todayPhysical);
        }

        ChannelSession upcomingOnline = onlineSessions.stream()
                .filter(session -> session.getSessionDate().isAfter(today))
                .findFirst()
                .orElse(null);
        if (upcomingOnline != null) {
            seedAppointment(upcomingOnline, patients.get(0), (short) 1, "Online consultation", creator);
            upcomingOnline.setLastNumberIssued((short) 1);
            channelSessionRepository.save(upcomingOnline);
        }

        ChannelSession pastPhysical = physicalSessions.stream()
                .filter(session -> session.getSessionDate().isBefore(today))
                .findFirst()
                .orElse(null);
        if (pastPhysical != null) {
            seedAppointment(pastPhysical, patients.get(0), (short) 1, "Completed visit", creator);
            pastPhysical.setLastNumberIssued((short) 1);
            pastPhysical.setNowServingNumber((short) 1);
            channelSessionRepository.save(pastPhysical);
        }
    }

    private Room ensureSeedRoom(int doctorIndex) {
        String roomCode = "R-SEED-" + String.format("%02d", doctorIndex + 1);
        return roomRepository.findByRoomCode(roomCode).orElseGet(() -> {
            Room created = roomRepository.save(Room.builder()
                    .roomCode(roomCode)
                    .name("Seed Clinic Room " + (doctorIndex + 1))
                    .floor(String.valueOf(doctorIndex + 1))
                    .active(true)
                    .build());
            log.info("Seeded room {}", roomCode);
            return created;
        });
    }

    private String statusForDate(LocalDate sessionDate, LocalDate today) {
        if (sessionDate.isBefore(today)) {
            return SessionStatus.COMPLETED.name();
        }
        if (sessionDate.isEqual(today)) {
            return SessionStatus.OPEN.name();
        }
        return SessionStatus.SCHEDULED.name();
    }

    private void clearSessionsForDoctor(Long doctorId) {
        entityManager.createNativeQuery("""
                DELETE FROM chat_messages
                WHERE consultation_id IN (
                    SELECT c.id FROM consultations c
                    JOIN appointments a ON a.id = c.appointment_id
                    JOIN sessions s ON s.id = a.session_id
                    WHERE s.doctor_id = :doctorId
                )
                """).setParameter("doctorId", doctorId).executeUpdate();

        entityManager.createNativeQuery("""
                DELETE FROM consultations
                WHERE appointment_id IN (
                    SELECT a.id FROM appointments a
                    JOIN sessions s ON s.id = a.session_id
                    WHERE s.doctor_id = :doctorId
                )
                """).setParameter("doctorId", doctorId).executeUpdate();

        entityManager.createNativeQuery("""
                DELETE FROM feedback
                WHERE appointment_id IN (
                    SELECT a.id FROM appointments a
                    JOIN sessions s ON s.id = a.session_id
                    WHERE s.doctor_id = :doctorId
                )
                """).setParameter("doctorId", doctorId).executeUpdate();

        entityManager.createNativeQuery("""
                DELETE FROM notifications
                WHERE session_id IN (SELECT id FROM sessions WHERE doctor_id = :doctorId)
                   OR appointment_id IN (
                        SELECT a.id FROM appointments a
                        JOIN sessions s ON s.id = a.session_id
                        WHERE s.doctor_id = :doctorId
                   )
                """).setParameter("doctorId", doctorId).executeUpdate();

        entityManager.createNativeQuery("""
                DELETE FROM appointments
                WHERE session_id IN (SELECT id FROM sessions WHERE doctor_id = :doctorId)
                """).setParameter("doctorId", doctorId).executeUpdate();

        entityManager.createNativeQuery("DELETE FROM sessions WHERE doctor_id = :doctorId")
                .setParameter("doctorId", doctorId)
                .executeUpdate();

        entityManager.flush();
    }

    private void seedAppointment(
            ChannelSession session,
            Patient patient,
            short number,
            String reason,
            User bookedBy
    ) {
        appointmentRepository.save(Appointment.builder()
                .bookingReference(demoBookingReference(session.getId(), number))
                .session(session)
                .patient(patient)
                .appointmentNumber(number)
                .reasonEnc(aesGcmService.encrypt(reason))
                .status(AppointmentStatus.BOOKED.name())
                .paymentStatus(PaymentStatus.PENDING.name())
                .feeAmount(session.getFeeLkr())
                .bookedBy(bookedBy)
                .bookedAt(OffsetDateTime.now())
                .build());
    }

    private String demoBookingReference(Long sessionId, short number) {
        return "MCSEED" + sessionId + "N" + number;
    }

    private Doctor resolveDoctor(String email) {
        return userRepository.findByEmailHash(hmacService.hashEmail(email))
                .flatMap(user -> doctorRepository.findByUserId(user.getId()))
                .orElse(null);
    }

    private Patient resolvePatient(String email) {
        return userRepository.findByEmailHash(hmacService.hashEmail(email))
                .flatMap(user -> patientRepository.findByUserId(user.getId()))
                .orElse(null);
    }

    private User resolveUser(String email) {
        return userRepository.findByEmailHash(hmacService.hashEmail(email)).orElse(null);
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
