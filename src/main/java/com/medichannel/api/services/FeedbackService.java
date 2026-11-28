package com.medichannel.api.services;

import com.medichannel.api.common.pagination.Pagination;
import com.medichannel.api.dto.request.feedback.CreateFeedbackRequest;
import com.medichannel.api.dto.request.feedback.UpdateFeedbackStatusRequest;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.feedback.FeedbackResponse;
import com.medichannel.api.dto.response.feedback.PublicFeedbackResponse;
import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.Feedback;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.entities.User;
import com.medichannel.api.enums.AppointmentStatus;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.mappers.FeedbackMapper;
import com.medichannel.api.repositories.AppointmentRepository;
import com.medichannel.api.repositories.DoctorRepository;
import com.medichannel.api.repositories.FeedbackRepository;
import com.medichannel.api.repositories.PatientRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class FeedbackService {

    private static final Set<String> FEEDBACK_STATUSES =
            Set.of("PENDING", "APPROVED", "HIDDEN", "REMOVED");

    private final FeedbackRepository feedbackRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final FeedbackMapper feedbackMapper;

    @Transactional(readOnly = true)
    public PageResponse<FeedbackResponse> list(
            String status,
            Long doctorId,
            Integer limit,
            Integer offset
    ) {
        Pagination.Params pageParams = Pagination.resolve(limit, offset);
        String normalisedStatus = normaliseStatus(status);

        Page<Feedback> page = feedbackRepository.search(
                normalisedStatus,
                doctorId,
                Pagination.toPageable(pageParams, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        return Pagination.fromPage(page, pageParams, feedbackMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public List<PublicFeedbackResponse> listPublic() {
        return feedbackRepository.findApprovedPublic()
                .stream()
                .map(this::mapToPublicResponse)
                .toList();
    }

    public FeedbackResponse updateStatus(
            Long id,
            UpdateFeedbackStatusRequest request,
            UserPrincipal principal
    ) {
        Feedback feedback = feedbackRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found with ID: " + id));

        String nextStatus = request.status().trim().toUpperCase();
        if (nextStatus.equals(feedback.getStatus())) {
            throw new ConflictException("Feedback is already " + nextStatus);
        }
        if (!FEEDBACK_STATUSES.contains(nextStatus)) {
            throw new BadRequestException(
                    "status must be one of PENDING, APPROVED, HIDDEN, REMOVED"
            );
        }

        User moderator = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        feedback.setStatus(nextStatus);
        feedback.setModeratedAt(OffsetDateTime.now());
        feedback.setModeratedBy(moderator);

        return feedbackMapper.toResponse(feedbackRepository.save(feedback));
    }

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

    private String normaliseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String value = status.trim().toUpperCase();
        if (!FEEDBACK_STATUSES.contains(value)) {
            throw new BadRequestException(
                    "status must be one of PENDING, APPROVED, HIDDEN, REMOVED"
            );
        }
        return value;
    }

    private PublicFeedbackResponse mapToPublicResponse(Feedback feedback) {
        return new PublicFeedbackResponse(
                feedback.getId(),
                feedback.getRating(),
                feedback.getComment(),
                feedback.getDoctor() != null ? feedback.getDoctor().getDisplayName() : null,
                feedback.getCreatedAt()
        );
    }
}
