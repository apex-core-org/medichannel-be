package com.medichannel.api.services;

import com.medichannel.api.dto.request.profile.UpdateProfileRequest;
import com.medichannel.api.dto.response.profile.ProfileResponse;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.entities.Role;
import com.medichannel.api.entities.User;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.repositories.PatientRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.security.crypto.AesGcmService;
import com.medichannel.api.security.crypto.HmacService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class ProfileService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final AesGcmService aesGcmService;
    private final HmacService hmacService;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public ProfileResponse getOwnProfile(UserPrincipal principal) {
        User user = loadUser(principal.getId());
        return toResponse(user);
    }

    public ProfileResponse updateOwnProfile(UserPrincipal principal, UpdateProfileRequest request, String ipAddress) {
        User user = loadUser(principal.getId());
        String roleName = resolvePrimaryRole(user).getName();

        user.setFullNameEnc(aesGcmService.encrypt(request.getFullName().trim()));

        if ("CUSTOMER".equals(roleName)) {
            updatePatientFields(user, request);
        }

        userRepository.save(user);

        auditLogService.record(
                principal,
                "PROFILE_UPDATED",
                "USER",
                user.getId(),
                ipAddress,
                Map.of("role", roleName)
        );

        return toResponse(user);
    }

    private void updatePatientFields(User user, UpdateProfileRequest request) {
        requirePatientField(request.getEmail(), "Email is required");
        requirePatientField(request.getNic(), "NIC is required");
        requirePatientField(request.getDateOfBirth(), "Date of birth is required");
        requirePatientField(request.getGender(), "Gender is required");
        requirePatientField(request.getPhone(), "Phone is required");
        requirePatientField(request.getAddress(), "Address is required");

        if (request.getAddress().trim().length() < 5) {
            throw new BadRequestException("Address must be 5–500 characters");
        }

        LocalDate dob = parsePastDate(request.getDateOfBirth().trim());

        Patient patient = patientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));

        String email = request.getEmail().trim().toLowerCase();
        String emailHash = hmacService.hashEmail(email);
        userRepository.findByEmailHash(emailHash).ifPresent(existing -> {
            if (!existing.getId().equals(user.getId())) {
                throw new ConflictException("An account with this email already exists");
            }
        });

        String nic = request.getNic().trim().toUpperCase();
        String nicHash = hmacService.hashNic(nic);
        patientRepository.findByNicHash(nicHash).ifPresent(existing -> {
            if (!existing.getId().equals(patient.getId())) {
                throw new ConflictException("A patient with this NIC already exists");
            }
        });

        String phone = request.getPhone().trim();
        String phoneHash = hmacService.hashPhone(phone);
        patientRepository.findByPhoneHash(phoneHash).ifPresent(existing -> {
            if (!existing.getId().equals(patient.getId())) {
                throw new ConflictException("A patient with this phone already exists");
            }
        });

        user.setEmailEnc(aesGcmService.encrypt(email));
        user.setEmailHash(emailHash);

        patient.setNicEnc(aesGcmService.encrypt(nic));
        patient.setNicHash(nicHash);
        patient.setDobEnc(aesGcmService.encrypt(dob.toString()));
        patient.setGender(request.getGender().trim().toUpperCase());
        patient.setPhoneEnc(aesGcmService.encrypt(phone));
        patient.setPhoneHash(phoneHash);
        patient.setAddressEnc(aesGcmService.encrypt(request.getAddress().trim()));
        patientRepository.save(patient);
    }

    private void requirePatientField(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(message);
        }
    }

    private LocalDate parsePastDate(String value) {
        try {
            LocalDate date = LocalDate.parse(value);
            if (!date.isBefore(LocalDate.now())) {
                throw new BadRequestException("Date of birth must be in the past");
            }
            return date;
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("dateOfBirth must be YYYY-MM-DD");
        }
    }

    private ProfileResponse toResponse(User user) {
        Role role = resolvePrimaryRole(user);
        ProfileResponse.ProfileResponseBuilder builder = ProfileResponse.builder()
                .userId(user.getId())
                .fullName(aesGcmService.decrypt(user.getFullNameEnc()))
                .email(aesGcmService.decrypt(user.getEmailEnc()))
                .role(role.getName());

        if ("CUSTOMER".equals(role.getName())) {
            Patient patient = patientRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
            builder
                    .nic(aesGcmService.decrypt(patient.getNicEnc()))
                    .dateOfBirth(aesGcmService.decrypt(patient.getDobEnc()))
                    .gender(patient.getGender())
                    .phone(aesGcmService.decrypt(patient.getPhoneEnc()))
                    .address(aesGcmService.decrypt(patient.getAddressEnc()));
        }

        return builder.build();
    }

    private User loadUser(Long userId) {
        return userRepository.findByIdWithRolesAndPermissions(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Role resolvePrimaryRole(User user) {
        return user.getRoles().stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("User has no role assigned"));
    }
}
