package com.medichannel.api.services;

import com.medichannel.api.dto.response.patient.PatientLookupResponse;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.repositories.PatientRepository;
import com.medichannel.api.security.crypto.AesGcmService;
import com.medichannel.api.security.crypto.HmacService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class PatientService {

    private final PatientRepository patientRepository;
    private final HmacService hmacService;
    private final AesGcmService aesGcmService;

    @Transactional(readOnly = true)
    public PatientLookupResponse lookupByNic(String nic) {
        if (nic == null || nic.isBlank()) {
            throw new BadRequestException("NIC is required");
        }

        String nicHash = hmacService.hashNic(nic);
        Patient patient = patientRepository.findByNicHash(nicHash)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        String fullName = aesGcmService.decrypt(patient.getUser().getFullNameEnc());
        return new PatientLookupResponse(patient.getId(), fullName);
    }
}
