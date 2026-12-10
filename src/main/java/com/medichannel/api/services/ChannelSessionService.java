package com.medichannel.api.services;

import com.medichannel.api.common.EnumNormalizer;
import com.medichannel.api.common.pagination.Pagination;
import com.medichannel.api.dto.request.channelsession.CancelChannelSessionRequest;
import com.medichannel.api.dto.request.channelsession.CreateChannelSessionRequest;
import com.medichannel.api.dto.request.channelsession.DelayChannelSessionRequest;
import com.medichannel.api.dto.request.channelsession.UpdateChannelSessionRequest;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.channelsession.ChannelSessionResponse;
import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.ChannelSession;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.Room;
import com.medichannel.api.entities.User;
import com.medichannel.api.enums.AppointmentStatus;
import com.medichannel.api.enums.SessionStatus;
import com.medichannel.api.enums.SessionType;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.mappers.ChannelSessionMapper;
import com.medichannel.api.repositories.AppointmentRepository;
import com.medichannel.api.repositories.ChannelSessionRepository;
import com.medichannel.api.repositories.DoctorRepository;
import com.medichannel.api.repositories.RoomRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.websocket.RealtimePusher;
import com.medichannel.api.websocket.dto.QueueUpdatePayload;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ChannelSessionService {

    private static final String AUDIT_ENTITY = "SESSION";

    private final ChannelSessionRepository channelSessionRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final RealtimePusher realtimePusher;
    private final ChannelSessionMapper channelSessionMapper;

    @Transactional(readOnly = true)
    public PageResponse<ChannelSessionResponse> list(
            LocalDate date,
            LocalDate fromDate,
            LocalDate toDate,
            String sessionType,
            Long doctorId,
            Long specialisationId,
            String status,
            Boolean bookableOnly,
            Integer limit,
            Integer offset
    ) {
        Pagination.Params pageParams = Pagination.resolve(limit, offset);
        boolean bookable = Boolean.TRUE.equals(bookableOnly);
        LocalDate today = LocalDate.now();
        LocalDate effectiveDate = date;
        LocalDate effectiveFrom = date != null ? null : fromDate;
        LocalDate effectiveTo = date != null ? null : toDate;
        if (bookable) {
            if (effectiveDate != null && effectiveDate.isBefore(today)) {
                return Pagination.of(List.of(), pageParams, 0);
            }
            if (effectiveDate == null) {
                if (effectiveFrom == null || effectiveFrom.isBefore(today)) {
                    effectiveFrom = today;
                }
            }
        }
        String normalisedType = EnumNormalizer.optionalName(sessionType, SessionType.class, "sessionType");
        String normalisedStatus = bookable
                ? null
                : EnumNormalizer.optionalName(status, SessionStatus.class, "status");

        if (effectiveFrom != null && effectiveTo != null && effectiveFrom.isAfter(effectiveTo)) {
            throw new BadRequestException("fromDate must be on or before toDate");
        }

        Page<ChannelSession> page = channelSessionRepository.search(
                effectiveDate,
                effectiveFrom,
                effectiveTo,
                normalisedType,
                doctorId,
                specialisationId,
                normalisedStatus,
                bookable,
                Pagination.toPageable(
                        pageParams,
                        Sort.by(Sort.Order.asc("sessionDate"), Sort.Order.asc("startTime"))
                )
        );

        return Pagination.fromPage(page, pageParams, channelSessionMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public PageResponse<ChannelSessionResponse> listMine(
            UserPrincipal principal,
            LocalDate date,
            LocalDate fromDate,
            LocalDate toDate,
            String sessionType,
            String status,
            Integer limit,
            Integer offset
    ) {
        Doctor doctor = doctorRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new AccessDeniedException("Insufficient permissions"));
        return list(date, fromDate, toDate, sessionType, doctor.getId(), null, status, false, limit, offset);
    }

    @Transactional(readOnly = true)
    public ChannelSessionResponse getById(Long id) {
        ChannelSession session = channelSessionRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        return channelSessionMapper.toResponse(session);
    }

    @Transactional
    public ChannelSessionResponse create(CreateChannelSessionRequest request, UserPrincipal principal) {
        SessionType type = EnumNormalizer.require(request.getSessionType(), SessionType.class, "sessionType");
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }

        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        if (!doctor.isActive()) {
            throw new BadRequestException("Doctor is not active");
        }

        Room room = resolveRoomForType(type, request.getRoomId());
        User creator = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        ChannelSession session = ChannelSession.builder()
                .doctor(doctor)
                .room(room)
                .sessionDate(request.getSessionDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .sessionType(type.name())
                .maxPatients(request.getMaxPatients())
                .minutesPerPatient(request.getMinutesPerPatient())
                .feeLkr(request.getFeeLkr())
                .status(SessionStatus.SCHEDULED.name())
                .delayMinutes((short) 0)
                .lastNumberIssued((short) 0)
                .nowServingNumber((short) 0)
                .createdBy(creator)
                .build();

        try {
            ChannelSession saved = channelSessionRepository.saveAndFlush(session);
            ChannelSession details = channelSessionRepository.findByIdWithDetails(saved.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
            return channelSessionMapper.toResponse(details);
        } catch (DataIntegrityViolationException ex) {
            throw overlapConflict(ex);
        }
    }

    @Transactional
    public ChannelSessionResponse update(Long id, UpdateChannelSessionRequest request) {
        ChannelSession session = channelSessionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));

        String status = session.getStatus();
        if (!SessionStatus.SCHEDULED.name().equals(status) && !SessionStatus.OPEN.name().equals(status)) {
            throw new BadRequestException("Only SCHEDULED or OPEN sessions can be updated");
        }

        SessionType type = EnumNormalizer.require(request.getSessionType(), SessionType.class, "sessionType");
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }
        if (request.getMaxPatients() < session.getLastNumberIssued()) {
            throw new BadRequestException("maxPatients cannot be less than numbers already issued");
        }

        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        if (!doctor.isActive()) {
            throw new BadRequestException("Doctor is not active");
        }

        Room room = resolveRoomForType(type, request.getRoomId());

        session.setDoctor(doctor);
        session.setRoom(room);
        session.setSessionDate(request.getSessionDate());
        session.setStartTime(request.getStartTime());
        session.setEndTime(request.getEndTime());
        session.setSessionType(type.name());
        session.setMaxPatients(request.getMaxPatients());
        session.setMinutesPerPatient(request.getMinutesPerPatient());
        session.setFeeLkr(request.getFeeLkr());

        try {
            channelSessionRepository.saveAndFlush(session);
            ChannelSession details = channelSessionRepository.findByIdWithDetails(session.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
            return channelSessionMapper.toResponse(details);
        } catch (DataIntegrityViolationException ex) {
            throw overlapConflict(ex);
        }
    }

    @Transactional
    public ChannelSessionResponse delay(
            Long id,
            DelayChannelSessionRequest request,
            UserPrincipal principal,
            String ipAddress
    ) {
        ChannelSession session = channelSessionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));

        // Doctors may delay only their own sessions; managers use SESSION_UPDATE without ownership.
        doctorRepository.findByUserId(principal.getId()).ifPresent(caller -> {
            if (!caller.getId().equals(session.getDoctor().getId())) {
                throw new AccessDeniedException("Insufficient permissions");
            }
        });

        if (SessionStatus.CANCELLED.name().equals(session.getStatus())
                || SessionStatus.COMPLETED.name().equals(session.getStatus())) {
            throw new BadRequestException("Cannot delay a " + session.getStatus() + " session");
        }

        short addedMinutes = request.getDelayMinutes();
        int nextDelay = session.getDelayMinutes() + addedMinutes;
        if (nextDelay > Short.MAX_VALUE) {
            throw new BadRequestException("delayMinutes total is too large");
        }
        session.setDelayMinutes((short) nextDelay);
        channelSessionRepository.save(session);

        // Notify before audit write so appointment queries do not flush an append-only audit row.
        notifyBookedPatientsSessionDelayed(session, addedMinutes);

        ChannelSession details = channelSessionRepository.findByIdWithDetails(session.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));

        auditLogService.record(
                principal,
                "SESSION_DELAYED",
                AUDIT_ENTITY,
                session.getId(),
                ipAddress,
                Map.of(
                        "addedMinutes", request.getDelayMinutes().intValue(),
                        "delayMinutes", (int) session.getDelayMinutes()
                )
        );

        return channelSessionMapper.toResponse(details);
    }

    @Transactional
    public ChannelSessionResponse cancel(
            Long id,
            CancelChannelSessionRequest request,
            UserPrincipal principal,
            String ipAddress
    ) {
        ChannelSession session = channelSessionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));

        String status = session.getStatus();
        if (SessionStatus.CANCELLED.name().equals(status)) {
            throw new BadRequestException("Session is already cancelled");
        }
        if (!SessionStatus.SCHEDULED.name().equals(status)
                && !SessionStatus.OPEN.name().equals(status)) {
            throw new BadRequestException("Only SCHEDULED or OPEN sessions can be cancelled");
        }

        User actor = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String cancelReason = request.getReason().trim();
        session.setStatus(SessionStatus.CANCELLED.name());
        session.setCancelReason(cancelReason);
        channelSessionRepository.save(session);

        // Capture active bookings before bulk cancel so we can notify them.
        List<Appointment> toNotify = appointmentRepository.findBySessionIdWithDetailsOrdered(session.getId())
                .stream()
                .filter(appointment -> !AppointmentStatus.CANCELLED.name().equals(appointment.getStatus())
                        && !AppointmentStatus.COMPLETED.name().equals(appointment.getStatus())
                        && !AppointmentStatus.NO_SHOW.name().equals(appointment.getStatus()))
                .toList();

        // Resolve doctor before cancelActiveBySessionId — that @Modifying query
        // clears the persistence context and would leave session.doctor uninitialized.
        Doctor doctor = doctorRepository.findByIdWithDetails(session.getDoctor().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        String doctorName = doctor.getDisplayName() != null ? doctor.getDisplayName() : "your doctor";
        Long doctorUserId = doctor.getUser() != null ? doctor.getUser().getId() : null;

        appointmentRepository.cancelActiveBySessionId(
                session.getId(),
                OffsetDateTime.now(),
                actor,
                "Session cancelled: " + cancelReason
        );

        if (doctorUserId != null) {
            notificationService.notifyUser(
                    doctorUserId,
                    "SESSION_CANCELLED",
                    "Session cancelled",
                    "Your session on " + session.getSessionDate()
                            + " was cancelled. Reason: " + cancelReason,
                    session.getId(),
                    null
            );
        }

        for (Appointment appointment : toNotify) {
            if (appointment.getPatient() == null || appointment.getPatient().getUser() == null) {
                continue;
            }
            notificationService.notifyUser(
                    appointment.getPatient().getUser().getId(),
                    "SESSION_CANCELLED",
                    "Session cancelled",
                    "Your session with " + doctorName + " was cancelled. Reason: " + cancelReason,
                    session.getId(),
                    appointment.getId()
            );
        }

        ChannelSession details = channelSessionRepository.findByIdWithDetails(session.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));

        broadcastQueue(details);

        auditLogService.record(
                principal,
                "SESSION_CANCELLED",
                AUDIT_ENTITY,
                session.getId(),
                ipAddress,
                Map.of("reason", session.getCancelReason())
        );

        return channelSessionMapper.toResponse(details);
    }

    @Transactional
    public ChannelSessionResponse start(Long id, UserPrincipal principal) {
        ChannelSession session = channelSessionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        assertDoctorOwns(session, principal);

        String status = session.getStatus();
        if (!SessionStatus.SCHEDULED.name().equals(status) && !SessionStatus.OPEN.name().equals(status)) {
            throw new BadRequestException("Only SCHEDULED or OPEN sessions can be started");
        }

        session.setStatus(SessionStatus.IN_PROGRESS.name());
        channelSessionRepository.save(session);

        notifyBookedPatientsSessionStarted(session);

        ChannelSession details = channelSessionRepository.findByIdWithDetails(session.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        return channelSessionMapper.toResponse(details);
    }

    @Transactional
    public ChannelSessionResponse end(Long id, UserPrincipal principal) {
        ChannelSession session = channelSessionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        assertDoctorOwns(session, principal);

        if (!SessionStatus.IN_PROGRESS.name().equals(session.getStatus())) {
            throw new BadRequestException("Only IN_PROGRESS sessions can be ended");
        }

        session.setStatus(SessionStatus.COMPLETED.name());
        channelSessionRepository.save(session);

        // Remaining waiting patients become NO_SHOW when the doctor ends the session.
        List<Appointment> remaining = appointmentRepository.findBySessionIdWithDetailsOrdered(session.getId());
        for (Appointment appointment : remaining) {
            String status = appointment.getStatus();
            if (!AppointmentStatus.BOOKED.name().equals(status)
                    && !AppointmentStatus.ARRIVED.name().equals(status)) {
                continue;
            }
            appointment.setStatus(AppointmentStatus.NO_SHOW.name());
            appointmentRepository.save(appointment);
        }

        ChannelSession details = channelSessionRepository.findByIdWithDetails(session.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        return channelSessionMapper.toResponse(details);
    }

    /** PHYSICAL requires an active room; ONLINE must have no room. */
    private Room resolveRoomForType(SessionType type, Long roomId) {
        if (type == SessionType.PHYSICAL) {
            if (roomId == null) {
                throw new BadRequestException("roomId is required for PHYSICAL sessions");
            }
            Room room = roomRepository.findById(roomId)
                    .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
            if (!room.isActive()) {
                throw new BadRequestException("Room is not active");
            }
            return room;
        }
        if (roomId != null) {
            throw new BadRequestException("roomId must be null for ONLINE sessions");
        }
        return null;
    }

    private void assertDoctorOwns(ChannelSession session, UserPrincipal principal) {
        Doctor caller = doctorRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new AccessDeniedException("Insufficient permissions"));
        if (!caller.getId().equals(session.getDoctor().getId())) {
            throw new AccessDeniedException("Insufficient permissions");
        }
    }

    private void notifyBookedPatientsSessionStarted(ChannelSession session) {
        String doctorName = doctorDisplayName(session);
        notifyActiveBookedPatients(
                session,
                "SESSION_STARTED",
                "Session started",
                "Your session with " + doctorName + " has started. Please be ready."
        );
    }

    private void notifyBookedPatientsSessionDelayed(ChannelSession session, short addedMinutes) {
        String doctorName = doctorDisplayName(session);
        notifyActiveBookedPatients(
                session,
                "SESSION_DELAYED",
                "Session delayed",
                "Your session with " + doctorName + " has been delayed by "
                        + addedMinutes + " minutes. Total delay is now "
                        + session.getDelayMinutes() + " minutes."
        );
    }

    private void notifyActiveBookedPatients(
            ChannelSession session,
            String notificationType,
            String title,
            String message
    ) {
        List<Appointment> appointments = appointmentRepository.findBySessionIdWithDetailsOrdered(session.getId());
        for (Appointment appointment : appointments) {
            if (AppointmentStatus.CANCELLED.name().equals(appointment.getStatus())
                    || AppointmentStatus.COMPLETED.name().equals(appointment.getStatus())
                    || AppointmentStatus.NO_SHOW.name().equals(appointment.getStatus())) {
                continue;
            }
            if (appointment.getPatient() == null || appointment.getPatient().getUser() == null) {
                continue;
            }
            notificationService.notifyUser(
                    appointment.getPatient().getUser().getId(),
                    notificationType,
                    title,
                    message,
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

    private static String doctorDisplayName(ChannelSession session) {
        if (session.getDoctor() != null && session.getDoctor().getDisplayName() != null) {
            return session.getDoctor().getDisplayName();
        }
        return "your doctor";
    }

    private ConflictException overlapConflict(DataIntegrityViolationException ex) {
        String message = ex.getMostSpecificCause() != null
                ? ex.getMostSpecificCause().getMessage()
                : ex.getMessage();
        if (message != null && (message.contains("ex_sessions_doctor_overlap")
                || message.contains("ex_sessions_room_overlap")
                || message.contains("overlap"))) {
            return new ConflictException("Session overlaps an existing doctor or room booking");
        }
        return new ConflictException("Session conflicts with an existing record");
    }
}
