package com.medichannel.api.services;

import com.medichannel.api.dto.request.specialisation.CreateSpecialisationRequest;
import com.medichannel.api.dto.request.specialisation.UpdateSpecialisationActiveRequest;
import com.medichannel.api.dto.request.specialisation.UpdateSpecialisationRequest;
import com.medichannel.api.dto.response.specialisation.SpecialisationResponse;
import com.medichannel.api.entities.Specialisation;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.repositories.SpecialisationRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SpecialisationService {

    private final SpecialisationRepository specialisationRepository;

    @CacheEvict(value = {"publicSpecialisations", "publicDoctors"}, allEntries = true)
    public SpecialisationResponse createSpecialisation(CreateSpecialisationRequest request) {

        String name = request.name().trim();

        if (specialisationRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Specialisation name already exists");
        }

        Specialisation specialisation = Specialisation.builder()
                .name(name)
                .description(blankToNull(request.description()))
                .active(true)
                .build();

        Specialisation saved = specialisationRepository.save(specialisation);

        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SpecialisationResponse> getAllSpecialisations(Boolean active, String name) {

        String nameFilter = blankToNull(name);
        boolean hasName = nameFilter != null;

        return specialisationRepository.findFiltered(active, hasName, hasName ? nameFilter : "")
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Cacheable("publicSpecialisations")
    @Transactional(readOnly = true)
    public List<SpecialisationResponse> listPublicActive() {
        return specialisationRepository.findFiltered(true, false, "")
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SpecialisationResponse getSpecialisationById(Long id) {

        return mapToResponse(findSpecialisationById(id));
    }

    @CacheEvict(value = {"publicSpecialisations", "publicDoctors"}, allEntries = true)
    public SpecialisationResponse updateSpecialisation(Long id, UpdateSpecialisationRequest request) {

        Specialisation specialisation = findSpecialisationById(id);

        String newName = request.name().trim();

        specialisationRepository.findByNameIgnoreCase(newName)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ConflictException("Specialisation name already exists");
                });

        specialisation.setName(newName);
        specialisation.setDescription(blankToNull(request.description()));

        Specialisation updated = specialisationRepository.save(specialisation);

        return mapToResponse(updated);
    }

    @CacheEvict(value = {"publicSpecialisations", "publicDoctors"}, allEntries = true)
    public void deleteSpecialisation(Long id) {

        Specialisation specialisation = findSpecialisationById(id);

        if (!specialisation.isActive()) {
            throw new ConflictException("Specialisation is already inactive");
        }

        specialisation.setActive(false);

        specialisationRepository.save(specialisation);
    }

    @CacheEvict(value = {"publicSpecialisations", "publicDoctors"}, allEntries = true)
    public SpecialisationResponse updateActive(Long id, UpdateSpecialisationActiveRequest request) {

        Specialisation specialisation = findSpecialisationById(id);
        boolean nextActive = Boolean.TRUE.equals(request.active());

        if (specialisation.isActive() == nextActive) {
            throw new ConflictException(
                    nextActive
                            ? "Specialisation is already active"
                            : "Specialisation is already inactive"
            );
        }

        specialisation.setActive(nextActive);

        return mapToResponse(specialisationRepository.save(specialisation));
    }

    private Specialisation findSpecialisationById(Long id) {

        return specialisationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Specialisation not found with ID: " + id
                        ));
    }

    private SpecialisationResponse mapToResponse(Specialisation specialisation) {

        return new SpecialisationResponse(
                specialisation.getId(),
                specialisation.getName(),
                specialisation.getDescription(),
                specialisation.isActive()
        );
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
