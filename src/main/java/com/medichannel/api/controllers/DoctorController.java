package com.medichannel.api.controllers;

import com.medichannel.api.dto.request.doctor.CreateDoctorRequest;
import com.medichannel.api.dto.request.doctor.UpdateDoctorActiveRequest;
import com.medichannel.api.dto.request.doctor.UpdateDoctorRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.doctor.DoctorResponse;
import com.medichannel.api.dto.response.doctor.PublicDoctorResponse;
import com.medichannel.api.services.DoctorService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;

    @PostMapping
    @PreAuthorize("hasAuthority('DOCTOR_PROFILE_WRITE')")
    public ResponseEntity<ApiResponse<DoctorResponse>> create(
            @Valid @RequestBody CreateDoctorRequest request
    ) {
        DoctorResponse data = doctorService.createDoctor(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Doctor profile created successfully", data));
    }

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<List<PublicDoctorResponse>>> listPublic() {
        List<PublicDoctorResponse> data = doctorService.listPublicActive();
        return ResponseEntity.ok(
                ApiResponse.ok("Doctors retrieved successfully", data)
        );
    }

    @GetMapping
    @PreAuthorize("hasAuthority('DOCTOR_PROFILE_READ')")
    public ResponseEntity<ApiResponse<List<DoctorResponse>>> getAll(
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Long specialisationId,
            @RequestParam(required = false) String name
    ) {
        List<DoctorResponse> data = doctorService.getAllDoctors(active, specialisationId, name);

        return ResponseEntity.ok(
                ApiResponse.ok("Doctor profiles retrieved successfully", data)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('DOCTOR_PROFILE_READ')")
    public ResponseEntity<ApiResponse<DoctorResponse>> getById(
            @PathVariable Long id
    ) {
        DoctorResponse data = doctorService.getDoctorById(id);

        return ResponseEntity.ok(
                ApiResponse.ok("Doctor profile retrieved successfully", data)
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('DOCTOR_PROFILE_UPDATE')")
    public ResponseEntity<ApiResponse<DoctorResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDoctorRequest request
    ) {
        DoctorResponse data = doctorService.updateDoctor(id, request);

        return ResponseEntity.ok(
                ApiResponse.ok("Doctor profile updated successfully", data)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('DOCTOR_PROFILE_UPDATE')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id
    ) {
        doctorService.deleteDoctor(id);

        return ResponseEntity.ok(
                ApiResponse.ok("Doctor profile deactivated successfully", null)
        );
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasAuthority('DOCTOR_PROFILE_UPDATE')")
    public ResponseEntity<ApiResponse<DoctorResponse>> updateActive(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDoctorActiveRequest request
    ) {
        DoctorResponse data = doctorService.updateActive(id, request);

        return ResponseEntity.ok(
                ApiResponse.ok(
                        Boolean.TRUE.equals(request.active())
                                ? "Doctor profile activated successfully"
                                : "Doctor profile deactivated successfully",
                        data
                )
        );
    }
}
