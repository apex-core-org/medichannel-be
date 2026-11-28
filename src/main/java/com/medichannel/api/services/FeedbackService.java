package com.medichannel.api.services;

import com.medichannel.api.dto.request.feedback.CreateFeedbackRequest;
import com.medichannel.api.dto.response.feedback.FeedbackResponse;
import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.Feedback;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.enums.AppointmentStatus;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.mappers.FeedbackMapper;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.repositories.AppointmentRepository;
import com.medichannel.api.repositories.DoctorRepository;
import com.medichannel.api.repositories.FeedbackRepository;
import com.medichannel.api.repositories.PatientRepository;
import com.medichannel.api.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final FeedbackMapper feedbackMapper;

    @Transactional
    public FeedbackResponse create(CreateFeedbackRequest request, UserPrincipal principal) {
        Patient patient = patientRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new AccessDeniedException("Insufficient permissions"));

        Appointment appointment = appointmentRepository.findByIdWithDetails(request.getAppointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (!appointment.getPatient().getId().equals(patient.getId())) {
            throw new AccessDeniedException("Insufficient permissions");
        }
        if (!AppointmentStatus.COMPLETED.name().equals(appointment.getStatus())) {
            throw new BadRequestException("Feedback is only allowed for completed appointments");
        }
        if (feedbackRepository.existsByAppointmentId(appointment.getId())) {
            throw new ConflictException("Feedback already submitted for this appointment");
        }

        Feedback saved = feedbackRepository.save(Feedback.builder()
                .appointment(appointment)
                .patient(patient)
                .doctor(appointment.getSession().getDoctor())
                .rating(request.getRating())
                .comment(request.getComment() == null || request.getComment().isBlank()
                        ? null
                        : request.getComment().trim())
                .status("PENDING")
                .build());

        return feedbackMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> listMine(UserPrincipal principal) {
        Patient patient = patientRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new AccessDeniedException("Insufficient permissions"));
        return feedbackRepository.findByPatientIdWithDetails(patient.getId()).stream()
                .map(feedbackMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> listReceived(UserPrincipal principal) {
        Doctor doctor = doctorRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new AccessDeniedException("Insufficient permissions"));
        return feedbackRepository.findByDoctorIdWithDetails(doctor.getId()).stream()
                .map(feedbackMapper::toResponse)
                .toList();
    }
}
