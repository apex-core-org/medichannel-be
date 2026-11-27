package com.medichannel.api.controllers;

import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.patient.PatientLookupResponse;
import com.medichannel.api.services.PatientService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;

    @GetMapping("/lookup")
    @PreAuthorize("hasAuthority('RECEPTION_READ')")
    public ResponseEntity<ApiResponse<PatientLookupResponse>> lookupByNic(
            @RequestParam String nic
    ) {
        PatientLookupResponse data = patientService.lookupByNic(nic);
        return ResponseEntity.ok(ApiResponse.ok("Patient found", data));
    }
}
