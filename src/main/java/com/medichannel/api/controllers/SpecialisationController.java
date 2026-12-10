package com.medichannel.api.controllers;

import com.medichannel.api.dto.request.specialisation.CreateSpecialisationRequest;
import com.medichannel.api.dto.request.specialisation.UpdateSpecialisationActiveRequest;
import com.medichannel.api.dto.request.specialisation.UpdateSpecialisationRequest;
import com.medichannel.api.dto.response.ApiResponse;
import com.medichannel.api.dto.response.specialisation.SpecialisationResponse;
import com.medichannel.api.services.SpecialisationService;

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
@RequestMapping("/api/specialisations")
@RequiredArgsConstructor
public class SpecialisationController {

    private final SpecialisationService specialisationService;

    @PostMapping
    @PreAuthorize("hasAuthority('SPECIALISATION_WRITE')")
    public ResponseEntity<ApiResponse<SpecialisationResponse>> create(
            @Valid @RequestBody CreateSpecialisationRequest request
    ) {
        SpecialisationResponse data = specialisationService.createSpecialisation(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Specialisation created successfully", data));
    }

    @GetMapping("/public")
    public ResponseEntity<ApiResponse<List<SpecialisationResponse>>> listPublic() {
        List<SpecialisationResponse> data = specialisationService.listPublicActive();
        return ResponseEntity.ok(
                ApiResponse.ok("Specialisations retrieved successfully", data)
        );
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SPECIALISATION_READ')")
    public ResponseEntity<ApiResponse<List<SpecialisationResponse>>> getAll(
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String name
    ) {

        List<SpecialisationResponse> data = specialisationService.getAllSpecialisations(active, name);

        return ResponseEntity.ok(
                ApiResponse.ok("Specialisations retrieved successfully", data)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SPECIALISATION_READ')")
    public ResponseEntity<ApiResponse<SpecialisationResponse>> getById(
            @PathVariable Long id
    ) {
        SpecialisationResponse data = specialisationService.getSpecialisationById(id);

        return ResponseEntity.ok(
                ApiResponse.ok("Specialisation retrieved successfully", data)
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SPECIALISATION_UPDATE')")
    public ResponseEntity<ApiResponse<SpecialisationResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSpecialisationRequest request
    ) {
        SpecialisationResponse data = specialisationService.updateSpecialisation(id, request);

        return ResponseEntity.ok(
                ApiResponse.ok("Specialisation updated successfully", data)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SPECIALISATION_UPDATE')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id
    ) {
        specialisationService.deleteSpecialisation(id);

        return ResponseEntity.ok(
                ApiResponse.ok("Specialisation deactivated successfully", null)
        );
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasAuthority('SPECIALISATION_UPDATE')")
    public ResponseEntity<ApiResponse<SpecialisationResponse>> updateActive(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSpecialisationActiveRequest request
    ) {
        SpecialisationResponse data = specialisationService.updateActive(id, request);

        return ResponseEntity.ok(
                ApiResponse.ok(
                        Boolean.TRUE.equals(request.active())
                                ? "Specialisation activated successfully"
                                : "Specialisation deactivated successfully",
                        data
                )
        );
    }
}
