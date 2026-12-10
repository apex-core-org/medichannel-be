package com.medichannel.api.controllers;

import com.medichannel.api.dto.request.patient.CreatePatientRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.patient.CreatePatientResponse;
import com.medichannel.api.dto.response.patient.PatientLookupResponse;
import com.medichannel.api.services.PatientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
    public ResponseEntity<ApiResponse<PatientLookupResponse>> lookup(
            @RequestParam(required = false) String nic,
            @RequestParam(required = false) String phone
    ) {
        PatientLookupResponse data = patientService.lookup(nic, phone);
        return ResponseEntity.ok(ApiResponse.ok("Patient found", data));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('RECEPTION_WRITE')")
    public ResponseEntity<ApiResponse<CreatePatientResponse>> create(
            @Valid @RequestBody CreatePatientRequest request
    ) {
        CreatePatientResponse data = patientService.createForReception(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Patient registered successfully", data));
    }
}
