package com.medichannel.api.services;

import com.medichannel.api.dto.response.NotificationResponse;
import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.ChannelSession;
import com.medichannel.api.entities.Notification;
import com.medichannel.api.entities.User;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.mappers.NotificationMapper;
import com.medichannel.api.repositories.AppointmentRepository;
import com.medichannel.api.repositories.ChannelSessionRepository;
import com.medichannel.api.repositories.NotificationRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.websocket.RealtimePusher;
import com.medichannel.api.websocket.WsMessageType;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final Set<String> ONCE_PER_APPOINTMENT = Set.of(
            "THREE_AWAY",
            "CALLED",
            "CONSULTATION_STARTED",
            "SESSION_STARTED"
    );

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final ChannelSessionRepository channelSessionRepository;
    private final AppointmentRepository appointmentRepository;
    private final NotificationMapper notificationMapper;
    private final RealtimePusher realtimePusher;

    /**
     * Runs in a nested transaction so a unique-constraint skip does not abort the caller TX
     * (PostgreSQL marks the whole TX aborted after a failed statement).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<NotificationResponse> notifyUser(
            Long userId,
            String notificationType,
            String title,
            String message,
            Long sessionId,
            Long appointmentId
    ) {
        if (appointmentId != null && ONCE_PER_APPOINTMENT.contains(notificationType)
                && notificationRepository.existsByAppointment_IdAndType(appointmentId, notificationType)) {
            log.debug(
                    "Skipping duplicate notification type={} appointmentId={}",
                    notificationType,
                    appointmentId
            );
            return Optional.empty();
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        ChannelSession session = null;
        if (sessionId != null) {
            session = channelSessionRepository.findById(sessionId)
                    .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        }

        Appointment appointment = null;
        if (appointmentId != null) {
            appointment = appointmentRepository.findById(appointmentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        }

        Notification notification = Notification.builder()
                .user(user)
                .type(notificationType)
                .title(title)
                .message(message)
                .session(session)
                .appointment(appointment)
                .read(false)
                .build();

        Notification saved;
        try {
            saved = notificationRepository.saveAndFlush(notification);
        } catch (DataIntegrityViolationException ex) {
            if (appointmentId != null && ONCE_PER_APPOINTMENT.contains(notificationType)) {
                log.debug(
                        "Skipping duplicate notification type={} appointmentId={}",
                        notificationType,
                        appointmentId
                );
                return Optional.empty();
            }
            throw ex;
        }

        NotificationResponse response = notificationMapper.toResponse(saved);
        schedulePush(userId, response);
        return Optional.of(response);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listOwn(UserPrincipal principal) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(principal.getId()).stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    @Transactional
    public NotificationResponse markRead(UserPrincipal principal, Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUser().getId().equals(principal.getId())) {
            throw new ResourceNotFoundException("Notification not found");
        }
        notification.setRead(true);
        return notificationMapper.toResponse(notification);
    }

    private void schedulePush(Long userId, NotificationResponse response) {
        Runnable push = () -> realtimePusher.sendToUser(userId, WsMessageType.NOTIFICATION, toPayload(response));

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    push.run();
                }
            });
        } else {
            push.run();
        }
    }

    private static Map<String, Object> toPayload(NotificationResponse response) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", response.id());
        payload.put("notificationType", response.notificationType());
        payload.put("title", response.title());
        payload.put("message", response.message());
        payload.put("sessionId", response.sessionId());
        payload.put("appointmentId", response.appointmentId());
        payload.put("sessionType", response.sessionType());
        payload.put("read", response.read());
        payload.put("createdAt", response.createdAt());
        return payload;
    }
}
