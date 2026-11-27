package com.medichannel.api.services;

import com.medichannel.api.common.pagination.Pagination;
import com.medichannel.api.dto.request.feedback.UpdateFeedbackStatusRequest;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.feedback.FeedbackResponse;
import com.medichannel.api.dto.response.feedback.PublicFeedbackResponse;
import com.medichannel.api.entities.Feedback;
import com.medichannel.api.entities.User;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.repositories.FeedbackRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.security.crypto.AesGcmService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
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
    private final UserRepository userRepository;
    private final AesGcmService aesGcmService;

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

        return Pagination.fromPage(page, pageParams, this::mapToResponse);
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

        User moderator = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        feedback.setStatus(nextStatus);
        feedback.setModeratedAt(OffsetDateTime.now());
        feedback.setModeratedBy(moderator);

        return mapToResponse(feedbackRepository.save(feedback));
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

    private FeedbackResponse mapToResponse(Feedback feedback) {
        String patientName = null;
        if (feedback.getPatient() != null && feedback.getPatient().getUser() != null) {
            patientName = aesGcmService.decrypt(feedback.getPatient().getUser().getFullNameEnc());
        }

        String moderatedByName = null;
        Long moderatedById = null;
        if (feedback.getModeratedBy() != null) {
            moderatedById = feedback.getModeratedBy().getId();
            moderatedByName = aesGcmService.decrypt(feedback.getModeratedBy().getFullNameEnc());
        }

        return new FeedbackResponse(
                feedback.getId(),
                feedback.getAppointment() != null ? feedback.getAppointment().getId() : null,
                feedback.getPatient() != null ? feedback.getPatient().getId() : null,
                patientName,
                feedback.getDoctor() != null ? feedback.getDoctor().getId() : null,
                feedback.getDoctor() != null ? feedback.getDoctor().getDisplayName() : null,
                feedback.getRating(),
                feedback.getComment(),
                feedback.getStatus(),
                feedback.getCreatedAt(),
                feedback.getModeratedAt(),
                moderatedById,
                moderatedByName
        );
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
