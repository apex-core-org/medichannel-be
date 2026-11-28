package com.medichannel.api.services;

import com.medichannel.api.dto.request.patient.CreatePatientRequest;
import com.medichannel.api.dto.response.patient.CreatePatientResponse;
import com.medichannel.api.dto.response.patient.PatientLookupResponse;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.entities.Role;
import com.medichannel.api.entities.User;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.repositories.PatientRepository;
import com.medichannel.api.repositories.RoleRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.crypto.AesGcmService;
import com.medichannel.api.security.crypto.HmacService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class PatientService {

    private static final String TEMP_PASSWORD_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final HmacService hmacService;
    private final AesGcmService aesGcmService;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional(readOnly = true)
    public PatientLookupResponse lookup(String nic, String phone) {
        boolean hasNic = nic != null && !nic.isBlank();
        boolean hasPhone = phone != null && !phone.isBlank();

        if (!hasNic && !hasPhone) {
            throw new BadRequestException("Provide NIC or phone to look up a patient");
        }
        if (hasNic && hasPhone) {
            throw new BadRequestException("Provide either NIC or phone, not both");
        }

        Patient patient;
        if (hasNic) {
            patient = patientRepository.findByNicHash(hmacService.hashNic(nic))
                    .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        } else {
            patient = patientRepository.findByPhoneHash(hmacService.hashPhone(phone))
                    .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        }

        String fullName = aesGcmService.decrypt(patient.getUser().getFullNameEnc());
        return new PatientLookupResponse(patient.getId(), fullName);
    }

    public CreatePatientResponse createForReception(CreatePatientRequest request) {
        String nic = request.nic().trim().toUpperCase();
        String phone = request.phone().trim();
        String nicHash = hmacService.hashNic(nic);
        String phoneHash = hmacService.hashPhone(phone);

        if (patientRepository.existsByNicHash(nicHash)) {
            throw new ConflictException("A patient with this NIC already exists");
        }
        if (patientRepository.existsByPhoneHash(phoneHash)) {
            throw new ConflictException("A patient with this phone already exists");
        }

        String email = resolveEmail(request.email(), nic);
        String emailHash = hmacService.hashEmail(email);
        if (userRepository.existsByEmailHash(emailHash)) {
            throw new ConflictException("An account with this email already exists");
        }

        Role customerRole = roleRepository.findByNameWithPermissions("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("CUSTOMER role is not seeded"));

        String temporaryPassword = generateTemporaryPassword();
        User user = User.builder()
                .emailEnc(aesGcmService.encrypt(email))
                .emailHash(emailHash)
                .passwordHash(passwordEncoder.encode(temporaryPassword))
                .fullNameEnc(aesGcmService.encrypt(request.fullName().trim()))
                .active(true)
                .mustChangePassword(true)
                .roles(Set.of(customerRole))
                .build();
        userRepository.save(user);

        Patient patient = Patient.builder()
                .user(user)
                .nicEnc(aesGcmService.encrypt(nic))
                .nicHash(nicHash)
                .dobEnc(aesGcmService.encrypt(request.dob().trim()))
                .gender(request.gender().trim().toUpperCase())
                .phoneEnc(aesGcmService.encrypt(phone))
                .phoneHash(phoneHash)
                .addressEnc(aesGcmService.encrypt(request.address().trim()))
                .build();
        patientRepository.save(patient);

        return new CreatePatientResponse(
                patient.getId(),
                request.fullName().trim(),
                email,
                temporaryPassword,
                true
        );
    }

    private String resolveEmail(String email, String nic) {
        if (email != null && !email.isBlank()) {
            return email.trim().toLowerCase();
        }
        String slug = nic.toLowerCase().replaceAll("[^a-z0-9]", "");
        return "walkin." + slug + "." + UUID.randomUUID().toString().substring(0, 8)
                + "@walkin.medichannel.local";
    }

    private String generateTemporaryPassword() {
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            int idx = secureRandom.nextInt(TEMP_PASSWORD_CHARS.length());
            sb.append(TEMP_PASSWORD_CHARS.charAt(idx));
        }
        sb.setCharAt(0, 'A');
        sb.setCharAt(1, 'a');
        sb.setCharAt(2, '1');
        return sb.toString();
    }
}
