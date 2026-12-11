package com.medichannel.api.services;

import com.medichannel.api.dto.request.consultation.SendChatMessageRequest;
import com.medichannel.api.dto.request.consultation.UpdateConsultationRequest;
import com.medichannel.api.dto.response.appointment.AppointmentResponse;
import com.medichannel.api.dto.response.consultation.ChatMessageResponse;
import com.medichannel.api.dto.response.consultation.ConsultationResponse;
import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.ChannelSession;
import com.medichannel.api.entities.ChatMessage;
import com.medichannel.api.entities.Consultation;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.User;
import com.medichannel.api.enums.AppointmentStatus;
import com.medichannel.api.enums.SessionStatus;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.mappers.AppointmentMapper;
import com.medichannel.api.mappers.ConsultationMapper;
import com.medichannel.api.repositories.AppointmentRepository;
import com.medichannel.api.repositories.ChannelSessionRepository;
import com.medichannel.api.repositories.ChatMessageRepository;
import com.medichannel.api.repositories.ConsultationRepository;
import com.medichannel.api.repositories.DoctorRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.security.crypto.AesGcmService;
import com.medichannel.api.websocket.RealtimePusher;
import com.medichannel.api.websocket.WsMessageType;
import com.medichannel.api.websocket.dto.AppointmentUpdatePayload;
import com.medichannel.api.websocket.dto.MessagePayload;
import com.medichannel.api.websocket.dto.QueueUpdatePayload;
import com.medichannel.api.websocket.dto.TypingPayload;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ConsultationService {

    private final ConsultationRepository consultationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final AppointmentRepository appointmentRepository;
    private final ChannelSessionRepository channelSessionRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AesGcmService aesGcmService;
    private final ConsultationMapper consultationMapper;
    private final AppointmentMapper appointmentMapper;
    private final RealtimePusher realtimePusher;
    private final AuditLogService auditLogService;

    @Transactional
    public AppointmentResponse call(Long appointmentId, UserPrincipal principal) {
        Doctor doctor = requireDoctor(principal);
        Appointment appointment = appointmentRepository.findByIdWithDetails(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        ChannelSession session = appointment.getSession();
        assertDoctorOwnsSession(doctor, session);

        if (!SessionStatus.IN_PROGRESS.name().equals(session.getStatus())) {
            throw new BadRequestException("Session must be IN_PROGRESS to call a patient");
        }
        String status = appointment.getStatus();
        if (!AppointmentStatus.BOOKED.name().equals(status)
                && !AppointmentStatus.ARRIVED.name().equals(status)) {
            throw new BadRequestException("Only BOOKED or ARRIVED appointments can be called");
        }

        ChannelSession locked = channelSessionRepository.findByIdForUpdate(session.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        locked.setNowServingNumber(appointment.getAppointmentNumber());
        channelSessionRepository.save(locked);

        appointment.setStatus(AppointmentStatus.IN_CONSULTATION.name());
        appointmentRepository.save(appointment);

        Consultation consultation = consultationRepository.findByAppointmentId(appointment.getId())
                .orElseGet(() -> consultationRepository.save(Consultation.builder()
                        .appointment(appointment)
                        .doctor(doctor)
                        .status("ACTIVE")
                        .startedAt(OffsetDateTime.now())
                        .build()));

        if (!"ACTIVE".equals(consultation.getStatus())) {
            throw new BadRequestException("Consultation is already ended");
        }

        Long patientUserId = appointment.getPatient().getUser().getId();
        notificationService.notifyUser(
                patientUserId,
                "CALLED",
                "You are being called",
                "Please proceed. Your number #" + appointment.getAppointmentNumber() + " is now serving.",
                locked.getId(),
                appointment.getId()
        );

        notifyThreeAway(locked);

        broadcastQueue(locked);
        pushAppointmentUpdate(patientUserId, appointment, locked.getId());

        Appointment details = appointmentRepository.findByIdWithDetails(appointment.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        return appointmentMapper.toResponse(details, true);
    }

    @Transactional
    public AppointmentResponse markNoShow(Long appointmentId, UserPrincipal principal) {
        Doctor doctor = requireDoctor(principal);
        Appointment appointment = appointmentRepository.findByIdWithDetails(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        assertDoctorOwnsSession(doctor, appointment.getSession());

        String status = appointment.getStatus();
        if (!AppointmentStatus.BOOKED.name().equals(status)
                && !AppointmentStatus.ARRIVED.name().equals(status)
                && !AppointmentStatus.IN_CONSULTATION.name().equals(status)) {
            throw new BadRequestException("Cannot mark no-show for status " + status);
        }

        appointment.setStatus(AppointmentStatus.NO_SHOW.name());
        appointmentRepository.save(appointment);

        consultationRepository.findByAppointmentId(appointment.getId()).ifPresent(consultation -> {
            if ("ACTIVE".equals(consultation.getStatus())) {
                consultation.setStatus("ENDED");
                consultation.setEndedAt(OffsetDateTime.now());
                consultationRepository.save(consultation);
            }
        });

        ChannelSession session = channelSessionRepository.findById(appointment.getSession().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        broadcastQueue(session);
        pushAppointmentUpdate(appointment.getPatient().getUser().getId(), appointment, session.getId());

        Appointment details = appointmentRepository.findByIdWithDetails(appointment.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        return appointmentMapper.toResponse(details, true);
    }

    @Transactional(readOnly = true)
    public ConsultationResponse getByAppointmentId(
            Long appointmentId,
            UserPrincipal principal,
            String ipAddress
    ) {
        Consultation consultation = consultationRepository.findByAppointmentIdWithDetails(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"));
        assertCanView(consultation, principal);
        recordConsultationOpened(consultation, principal, ipAddress);
        return consultationMapper.toResponse(consultation);
    }

    @Transactional(readOnly = true)
    public ConsultationResponse getById(Long id, UserPrincipal principal, String ipAddress) {
        Consultation consultation = consultationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"));
        assertCanView(consultation, principal);
        recordConsultationOpened(consultation, principal, ipAddress);
        return consultationMapper.toResponse(consultation);
    }

    private void recordConsultationOpened(
            Consultation consultation,
            UserPrincipal principal,
            String ipAddress
    ) {
        Long appointmentId = consultation.getAppointment() != null
                ? consultation.getAppointment().getId()
                : null;
        auditLogService.record(
                principal,
                "CONSULTATION_OPENED",
                "CONSULTATION",
                consultation.getId(),
                ipAddress,
                java.util.Map.of(
                        "consultationId", consultation.getId(),
                        "appointmentId", appointmentId == null ? -1L : appointmentId
                )
        );
    }

    @Transactional(readOnly = true)
    public List<ConsultationResponse> listMineEnded(UserPrincipal principal) {
        return consultationRepository.findEndedByPatientUserId(principal.getId()).stream()
                .map(consultationMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ConsultationResponse> listMineActive(UserPrincipal principal) {
        return consultationRepository.findActiveByPatientUserId(principal.getId()).stream()
                .map(consultationMapper::toResponse)
                .toList();
    }

    @Transactional
    public ConsultationResponse updateNotes(
            Long id,
            UpdateConsultationRequest request,
            UserPrincipal principal
    ) {
        Consultation consultation = consultationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"));
        assertDoctorOwnsConsultation(consultation, principal);
        if (!"ACTIVE".equals(consultation.getStatus())) {
            throw new BadRequestException("Only ACTIVE consultations can be updated");
        }

        if (request.getDiagnosis() != null) {
            consultation.setDiagnosisEnc(encryptBlankToNull(request.getDiagnosis()));
        }
        if (request.getAdvice() != null) {
            consultation.setAdviceEnc(encryptBlankToNull(request.getAdvice()));
        }
        if (request.getPrescription() != null) {
            consultation.setPrescriptionEnc(encryptBlankToNull(request.getPrescription()));
        }
        consultationRepository.save(consultation);

        return consultationMapper.toResponse(
                consultationRepository.findByIdWithDetails(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"))
        );
    }

    @Transactional
    public ConsultationResponse end(Long id, UserPrincipal principal) {
        Consultation consultation = consultationRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"));
        assertDoctorOwnsConsultation(consultation, principal);
        if (!"ACTIVE".equals(consultation.getStatus())) {
            throw new BadRequestException("Consultation is already ended");
        }

        consultation.setStatus("ENDED");
        consultation.setEndedAt(OffsetDateTime.now());
        consultationRepository.save(consultation);

        Appointment appointment = consultation.getAppointment();
        appointment.setStatus(AppointmentStatus.COMPLETED.name());
        appointmentRepository.save(appointment);

        ChannelSession session = appointment.getSession();
        broadcastQueue(session);
        pushAppointmentUpdate(appointment.getPatient().getUser().getId(), appointment, session.getId());

        return consultationMapper.toResponse(
                consultationRepository.findByIdWithDetails(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"))
        );
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> listMessages(Long consultationId, UserPrincipal principal) {
        Consultation consultation = consultationRepository.findByIdWithDetails(consultationId)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"));
        assertCanView(consultation, principal);
        return chatMessageRepository.findByConsultationIdOrderBySentAtAsc(consultationId).stream()
                .map(consultationMapper::toMessageResponse)
                .toList();
    }

    @Transactional
    public ChatMessageResponse sendMessage(
            Long consultationId,
            SendChatMessageRequest request,
            UserPrincipal principal
    ) {
        Consultation consultation = consultationRepository.findByIdWithDetails(consultationId)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"));
        assertCanView(consultation, principal);
        if (!"ACTIVE".equals(consultation.getStatus())) {
            throw new BadRequestException("Cannot chat on an ended consultation");
        }
        if (!"ONLINE".equals(consultation.getAppointment().getSession().getSessionType())) {
            throw new BadRequestException("Chat is only available for ONLINE sessions");
        }

        User sender = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        ChatMessage saved = chatMessageRepository.save(ChatMessage.builder()
                .consultation(consultation)
                .sender(sender)
                .contentEnc(aesGcmService.encrypt(request.getContent().trim()))
                .sentAt(OffsetDateTime.now())
                .build());

        ChatMessageResponse response = consultationMapper.toMessageResponse(saved);
        Long recipientUserId = resolveOtherPartyUserId(consultation, principal.getId());
        if (recipientUserId != null) {
            var appointment = consultation.getAppointment();
            var session = appointment.getSession();
            realtimePusher.sendMessage(recipientUserId, MessagePayload.builder()
                    .consultationId(consultationId)
                    .messageId(saved.getId())
                    .senderUserId(principal.getId())
                    .appointmentId(appointment.getId())
                    .sessionId(session.getId())
                    .content(request.getContent().trim())
                    .sentAt(saved.getSentAt())
                    .build());
        }
        return response;
    }

    @Transactional(readOnly = true)
    public void setTyping(Long consultationId, boolean typing, UserPrincipal principal) {
        Consultation consultation = consultationRepository.findByIdWithDetails(consultationId)
                .orElseThrow(() -> new ResourceNotFoundException("Consultation not found"));
        assertCanView(consultation, principal);
        if (!"ACTIVE".equals(consultation.getStatus())) {
            throw new BadRequestException("Cannot chat on an ended consultation");
        }
        if (!"ONLINE".equals(consultation.getAppointment().getSession().getSessionType())) {
            throw new BadRequestException("Chat is only available for ONLINE sessions");
        }

        Long recipientUserId = resolveOtherPartyUserId(consultation, principal.getId());
        if (recipientUserId == null) {
            return;
        }
        realtimePusher.sendToUser(
                recipientUserId,
                WsMessageType.TYPING,
                TypingPayload.builder()
                        .consultationId(consultationId)
                        .senderUserId(principal.getId())
                        .typing(typing)
                        .build()
        );
    }

    private void notifyThreeAway(ChannelSession session) {
        int targetNumber = session.getNowServingNumber() + 3;
        if (targetNumber <= 0) {
            return;
        }
        List<Appointment> appointments = appointmentRepository.findBySessionIdWithDetailsOrdered(session.getId());
        for (Appointment appointment : appointments) {
            if (appointment.getAppointmentNumber() != targetNumber) {
                continue;
            }
            if (!AppointmentStatus.BOOKED.name().equals(appointment.getStatus())
                    && !AppointmentStatus.ARRIVED.name().equals(appointment.getStatus())) {
                continue;
            }
            notificationService.notifyUser(
                    appointment.getPatient().getUser().getId(),
                    "THREE_AWAY",
                    "You are 3 numbers away",
                    "Please stay nearby. About 3 patients remain before your turn (#"
                            + appointment.getAppointmentNumber() + ").",
                    session.getId(),
                    appointment.getId()
            );
        }
    }

    private void broadcastQueue(ChannelSession session) {
        short numbersLeft = (short) Math.max(0, session.getMaxPatients() - session.getLastNumberIssued());
        realtimePusher.broadcastQueueUpdate(QueueUpdatePayload.builder()
                .sessionId(session.getId())
                .nowServingNumber((int) session.getNowServingNumber())
                .status(session.getStatus())
                .delayMinutes((int) session.getDelayMinutes())
                .lastNumberIssued((int) session.getLastNumberIssued())
                .numbersLeft((int) numbersLeft)
                .updatedAt(OffsetDateTime.now())
                .build());
    }

    private void pushAppointmentUpdate(Long userId, Appointment appointment, Long sessionId) {
        realtimePusher.sendAppointmentUpdate(userId, AppointmentUpdatePayload.builder()
                .appointmentId(appointment.getId())
                .sessionId(sessionId)
                .status(appointment.getStatus())
                .appointmentNumber((int) appointment.getAppointmentNumber())
                .build());
    }

    private Doctor requireDoctor(UserPrincipal principal) {
        return doctorRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new AccessDeniedException("Insufficient permissions"));
    }

    private void assertDoctorOwnsSession(Doctor doctor, ChannelSession session) {
        if (!doctor.getId().equals(session.getDoctor().getId())) {
            throw new AccessDeniedException("Insufficient permissions");
        }
    }

    private void assertDoctorOwnsConsultation(Consultation consultation, UserPrincipal principal) {
        Doctor doctor = requireDoctor(principal);
        if (!doctor.getId().equals(consultation.getDoctor().getId())) {
            throw new AccessDeniedException("Insufficient permissions");
        }
    }

    private void assertCanView(Consultation consultation, UserPrincipal principal) {
        Long userId = principal.getId();
        Long doctorUserId = consultation.getDoctor().getUser() != null
                ? consultation.getDoctor().getUser().getId()
                : doctorRepository.findById(consultation.getDoctor().getId())
                .map(d -> d.getUser().getId())
                .orElse(null);
        Long patientUserId = consultation.getAppointment().getPatient().getUser().getId();
        if (userId.equals(doctorUserId) || userId.equals(patientUserId)) {
            return;
        }
        // Doctor entity may have lazy user; fall back to doctor profile lookup
        if (doctorRepository.findByUserId(userId)
                .map(d -> d.getId().equals(consultation.getDoctor().getId()))
                .orElse(false)) {
            return;
        }
        throw new AccessDeniedException("Insufficient permissions");
    }

    private Long resolveOtherPartyUserId(Consultation consultation, Long senderUserId) {
        Long patientUserId = consultation.getAppointment().getPatient().getUser().getId();
        if (!senderUserId.equals(patientUserId)) {
            return patientUserId;
        }
        return doctorRepository.findById(consultation.getDoctor().getId())
                .map(d -> d.getUser().getId())
                .orElse(null);
    }

    private String encryptBlankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return aesGcmService.encrypt(value.trim());
    }
}
