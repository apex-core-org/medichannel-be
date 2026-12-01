package com.medichannel.api.services;

import com.medichannel.api.dto.request.doctor.CreateDoctorRequest;
import com.medichannel.api.dto.request.doctor.UpdateDoctorActiveRequest;
import com.medichannel.api.dto.request.doctor.UpdateDoctorRequest;
import com.medichannel.api.dto.response.doctor.DoctorResponse;
import com.medichannel.api.dto.response.doctor.PublicDoctorResponse;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.Specialisation;
import com.medichannel.api.entities.User;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.repositories.DoctorRepository;
import com.medichannel.api.repositories.SpecialisationRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.crypto.AesGcmService;

import lombok.RequiredArgsConstructor;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final SpecialisationRepository specialisationRepository;
    private final AesGcmService aesGcmService;

    @CacheEvict(value = "publicDoctors", allEntries = true)
    public DoctorResponse createDoctor(CreateDoctorRequest request) {

        User user = userRepository.findByIdWithRolesAndPermissions(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + request.userId()));

        if (!user.isActive()) {
            throw new BadRequestException("User account is not active");
        }

        boolean isDoctor = user.getRoles().stream()
                .anyMatch(role -> "DOCTOR".equals(role.getName()));
        if (!isDoctor) {
            throw new BadRequestException("User must have the DOCTOR role");
        }

        if (doctorRepository.existsByUserId(user.getId())) {
            throw new ConflictException("Doctor profile already exists for this user");
        }

        String slmc = request.slmcRegNumber().trim();
        if (doctorRepository.existsBySlmcRegNumber(slmc)) {
            throw new ConflictException("SLMC registration number already exists");
        }

        Specialisation specialisation = findActiveSpecialisation(request.specialisationId());

        Doctor doctor = Doctor.builder()
                .user(user)
                .specialisation(specialisation)
                .displayName(request.displayName().trim())
                .slmcRegNumber(slmc)
                .qualifications(blankToNull(request.qualifications()))
                .consultationFee(request.consultationFee())
                .bio(blankToNull(request.bio()))
                .active(true)
                .build();

        Doctor saved = doctorRepository.save(doctor);

        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> getAllDoctors(Boolean active, Long specialisationId, String name) {

        String nameFilter = blankToNull(name);
        boolean hasName = nameFilter != null;

        return doctorRepository.findFiltered(
                        active,
                        specialisationId,
                        hasName,
                        hasName ? nameFilter : ""
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Cacheable("publicDoctors")
    @Transactional(readOnly = true)
    public List<PublicDoctorResponse> listPublicActive() {
        return doctorRepository.findFiltered(true, null, false, "")
                .stream()
                .map(this::mapToPublicResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DoctorResponse getDoctorById(Long id) {

        return mapToResponse(findDoctorById(id));
    }

    @CacheEvict(value = "publicDoctors", allEntries = true)
    public DoctorResponse updateDoctor(Long id, UpdateDoctorRequest request) {

        Doctor doctor = findDoctorById(id);

        String newSlmc = request.slmcRegNumber().trim();
        doctorRepository.findBySlmcRegNumber(newSlmc)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ConflictException("SLMC registration number already exists");
                });

        Specialisation specialisation = resolveSpecialisationForUpdate(
                doctor.getSpecialisation().getId(),
                request.specialisationId()
        );

        doctor.setSpecialisation(specialisation);
        doctor.setDisplayName(request.displayName().trim());
        doctor.setSlmcRegNumber(newSlmc);
        doctor.setQualifications(blankToNull(request.qualifications()));
        doctor.setConsultationFee(request.consultationFee());
        doctor.setBio(blankToNull(request.bio()));

        Doctor updated = doctorRepository.save(doctor);

        return mapToResponse(updated);
    }

    @CacheEvict(value = "publicDoctors", allEntries = true)
    public void deleteDoctor(Long id) {

        Doctor doctor = findDoctorById(id);

        if (!doctor.isActive()) {
            throw new ConflictException("Doctor profile is already inactive");
        }

        doctor.setActive(false);

        doctorRepository.save(doctor);
    }

    @CacheEvict(value = "publicDoctors", allEntries = true)
    public DoctorResponse updateActive(Long id, UpdateDoctorActiveRequest request) {

        Doctor doctor = findDoctorById(id);
        boolean nextActive = Boolean.TRUE.equals(request.active());

        if (doctor.isActive() == nextActive) {
            throw new ConflictException(
                    nextActive
                            ? "Doctor profile is already active"
                            : "Doctor profile is already inactive"
            );
        }

        doctor.setActive(nextActive);

        return mapToResponse(doctorRepository.save(doctor));
    }

    private Doctor findDoctorById(Long id) {

        return doctorRepository.findByIdWithDetails(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Doctor not found with ID: " + id
                        ));
    }

    private Specialisation findActiveSpecialisation(Long specialisationId) {

        Specialisation specialisation = findSpecialisation(specialisationId);

        if (!specialisation.isActive()) {
            throw new BadRequestException("Specialisation is not active");
        }

        return specialisation;
    }

    private Specialisation resolveSpecialisationForUpdate(Long currentId, Long requestedId) {

        if (currentId.equals(requestedId)) {
            return findSpecialisation(requestedId);
        }

        return findActiveSpecialisation(requestedId);
    }

    private Specialisation findSpecialisation(Long specialisationId) {

        return specialisationRepository.findById(specialisationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Specialisation not found with ID: " + specialisationId
                        ));
    }

    private DoctorResponse mapToResponse(Doctor doctor) {

        User user = doctor.getUser();
        Specialisation specialisation = doctor.getSpecialisation();

        return new DoctorResponse(
                doctor.getId(),
                user.getId(),
                aesGcmService.decrypt(user.getFullNameEnc()),
                specialisation.getId(),
                specialisation.getName(),
                doctor.getDisplayName(),
                doctor.getSlmcRegNumber(),
                doctor.getQualifications(),
                doctor.getConsultationFee(),
                doctor.getBio(),
                doctor.isActive()
        );
    }

    private PublicDoctorResponse mapToPublicResponse(Doctor doctor) {
        Specialisation specialisation = doctor.getSpecialisation();

        return new PublicDoctorResponse(
                doctor.getId(),
                doctor.getDisplayName(),
                specialisation.getId(),
                specialisation.getName(),
                doctor.getQualifications(),
                doctor.getConsultationFee(),
                doctor.getBio(),
                doctor.getSlmcRegNumber()
        );
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
