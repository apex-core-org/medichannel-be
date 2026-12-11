package com.medichannel.api.services;

import com.medichannel.api.common.EnumNormalizer;
import com.medichannel.api.common.pagination.Pagination;
import com.medichannel.api.dto.request.appointment.BookAppointmentRequest;
import com.medichannel.api.dto.request.appointment.CancelAppointmentRequest;
import com.medichannel.api.dto.request.appointment.RecordPaymentRequest;
import com.medichannel.api.dto.request.appointment.WalkInBookRequest;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.appointment.AppointmentResponse;
import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.ChannelSession;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.entities.User;
import com.medichannel.api.enums.AppointmentStatus;
import com.medichannel.api.enums.PaymentMethod;
import com.medichannel.api.enums.PaymentStatus;
import com.medichannel.api.enums.SessionStatus;
import com.medichannel.api.enums.SessionType;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.mappers.AppointmentMapper;
import com.medichannel.api.repositories.AppointmentRepository;
import com.medichannel.api.repositories.ChannelSessionRepository;
import com.medichannel.api.repositories.DoctorRepository;
import com.medichannel.api.repositories.PatientRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.security.crypto.AesGcmService;
import com.medichannel.api.websocket.RealtimePusher;
import com.medichannel.api.websocket.dto.QueueUpdatePayload;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppointmentRepository appointmentRepository;
    private final ChannelSessionRepository channelSessionRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final AesGcmService aesGcmService;
    private final AppointmentMapper appointmentMapper;
    private final RealtimePusher realtimePusher;

    @Transactional
    public AppointmentResponse book(BookAppointmentRequest request, UserPrincipal principal) {
        Patient patient = patientRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new BadRequestException("Patient profile not found"));
        return createBooking(request.getSessionId(), patient, request.getReason().trim(), principal.getId());
    }

    @Transactional
    public AppointmentResponse walkIn(WalkInBookRequest request, UserPrincipal principal) {
        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        return createBooking(request.getSessionId(), patient, request.getReason().trim(), principal.getId());
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> listMine(
            UserPrincipal principal,
            LocalDate date,
            LocalDate fromDate,
            LocalDate toDate,
            String status,
            String paymentStatus,
            Long sessionId,
            String bookingReference,
            Integer limit,
            Integer offset
    ) {
        Patient patient = patientRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new BadRequestException("Patient profile not found"));

        Pagination.Params pageParams = Pagination.resolve(limit, offset);
        LocalDate effectiveFrom = date != null ? null : fromDate;
        LocalDate effectiveTo = date != null ? null : toDate;
        validateDateRange(effectiveFrom, effectiveTo);

        Page<Appointment> page = appointmentRepository.searchOwn(
                patient.getId(),
                date,
                effectiveFrom,
                effectiveTo,
                EnumNormalizer.optionalName(status, AppointmentStatus.class, "status"),
                EnumNormalizer.optionalName(paymentStatus, PaymentStatus.class, "paymentStatus"),
                sessionId,
                blankToNull(bookingReference),
                Pagination.toPageable(pageParams, defaultSort())
        );

        return Pagination.fromPage(page, pageParams, a -> appointmentMapper.toResponse(a, true));
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> searchAll(
            LocalDate date,
            LocalDate fromDate,
            LocalDate toDate,
            String status,
            String paymentStatus,
            Long sessionId,
            String bookingReference,
            Integer limit,
            Integer offset
    ) {
        Pagination.Params pageParams = Pagination.resolve(limit, offset);
        LocalDate effectiveDate = date;
        LocalDate effectiveFrom = date != null ? null : fromDate;
        LocalDate effectiveTo = date != null ? null : toDate;

        // Reception desk default: today in Colombo when no date filters provided
        if (effectiveDate == null && effectiveFrom == null && effectiveTo == null
                && sessionId == null && blankToNull(bookingReference) == null) {
            effectiveDate = LocalDate.now();
        }
        validateDateRange(effectiveFrom, effectiveTo);

        Page<Appointment> page = appointmentRepository.searchAll(
                effectiveDate,
                effectiveFrom,
                effectiveTo,
                EnumNormalizer.optionalName(status, AppointmentStatus.class, "status"),
                EnumNormalizer.optionalName(paymentStatus, PaymentStatus.class, "paymentStatus"),
                sessionId,
                blankToNull(bookingReference),
                Pagination.toPageable(pageParams, defaultSort())
        );

        return Pagination.fromPage(page, pageParams, a -> appointmentMapper.toResponse(a, false));
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> listForDoctorSession(Long sessionId, UserPrincipal principal) {
        ChannelSession session = channelSessionRepository.findByIdWithDetails(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));
        assertDoctorOwns(session, principal);

        return appointmentRepository.findBySessionIdWithDetailsOrdered(sessionId).stream()
                .map(a -> appointmentMapper.toResponse(a, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getById(Long id, UserPrincipal principal) {
        Appointment appointment = appointmentRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        boolean owner = isOwner(appointment, principal);
        boolean reception = hasAuthority(principal, "RECEPTION_READ")
                || hasAuthority(principal, "RECEPTION_WRITE")
                || hasAuthority(principal, "RECEPTION_UPDATE");

        if (!owner && !reception) {
            throw new AccessDeniedException("Insufficient permissions");
        }

        return appointmentMapper.toResponse(appointment, owner);
    }

    @Transactional
    public AppointmentResponse cancel(
            Long id,
            CancelAppointmentRequest request,
            UserPrincipal principal
    ) {
        Appointment appointment = appointmentRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (!isOwner(appointment, principal)) {
            throw new AccessDeniedException("Insufficient permissions");
        }

        if (AppointmentStatus.CANCELLED.name().equals(appointment.getStatus())) {
            throw new BadRequestException("Appointment is already cancelled");
        }
        if (AppointmentStatus.COMPLETED.name().equals(appointment.getStatus())
                || AppointmentStatus.NO_SHOW.name().equals(appointment.getStatus())
                || AppointmentStatus.IN_CONSULTATION.name().equals(appointment.getStatus())) {
            throw new BadRequestException("Cannot cancel an appointment in status " + appointment.getStatus());
        }
        if (!PaymentStatus.PENDING.name().equals(appointment.getPaymentStatus())) {
            throw new BadRequestException("Only unpaid appointments can be cancelled");
        }

        ChannelSession session = appointment.getSession();
        LocalDateTime sessionStart = LocalDateTime.of(session.getSessionDate(), session.getStartTime());
        LocalDateTime now = LocalDateTime.now();
        if (!now.isBefore(sessionStart.minusHours(3))) {
            throw new BadRequestException("Cancellation closes 3 hours before the session starts");
        }

        User actor = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        appointment.setStatus(AppointmentStatus.CANCELLED.name());
        appointment.setCancelledAt(OffsetDateTime.now());
        appointment.setCancelledBy(actor);
        if (request != null && request.getReason() != null && !request.getReason().isBlank()) {
            appointment.setCancelReason(request.getReason().trim());
        }
        appointmentRepository.save(appointment);

        Appointment details = appointmentRepository.findByIdWithDetails(appointment.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        return appointmentMapper.toResponse(details, true);
    }

    @Transactional
    public AppointmentResponse checkIn(Long id) {
        Appointment appointment = appointmentRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (!AppointmentStatus.BOOKED.name().equals(appointment.getStatus())) {
            throw new BadRequestException("Only BOOKED appointments can be checked in");
        }
        if (!SessionType.PHYSICAL.name().equals(appointment.getSession().getSessionType())) {
            throw new BadRequestException("Check-in is only for PHYSICAL appointments");
        }

        appointment.setStatus(AppointmentStatus.ARRIVED.name());
        appointment.setArrivedAt(OffsetDateTime.now());
        appointmentRepository.save(appointment);

        Appointment details = appointmentRepository.findByIdWithDetails(appointment.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        return appointmentMapper.toResponse(details, false);
    }

    @Transactional
    public AppointmentResponse recordPayment(Long id, RecordPaymentRequest request) {
        Appointment appointment = appointmentRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (AppointmentStatus.CANCELLED.name().equals(appointment.getStatus())) {
            throw new BadRequestException("Cannot record payment for a cancelled appointment");
        }

        PaymentStatus paymentStatus = EnumNormalizer.require(
                request.getPaymentStatus(), PaymentStatus.class, "paymentStatus"
        );

        if (paymentStatus == PaymentStatus.PAID) {
            PaymentMethod method = EnumNormalizer.require(
                    request.getPaymentMethod(), PaymentMethod.class, "paymentMethod"
            );
            appointment.setPaymentStatus(PaymentStatus.PAID.name());
            appointment.setPaymentMethod(method.name());
            appointment.setPaidAt(OffsetDateTime.now());
        } else {
            appointment.setPaymentStatus(PaymentStatus.PENDING.name());
            appointment.setPaymentMethod(null);
            appointment.setPaidAt(null);
        }

        appointmentRepository.save(appointment);

        Appointment details = appointmentRepository.findByIdWithDetails(appointment.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
        return appointmentMapper.toResponse(details, false);
    }

    private AppointmentResponse createBooking(
            Long sessionId,
            Patient patient,
            String reason,
            Long bookedByUserId
    ) {
        ChannelSession session = channelSessionRepository.findByIdForUpdate(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found"));

        String sessionStatus = session.getStatus();
        if (!SessionStatus.SCHEDULED.name().equals(sessionStatus)
                && !SessionStatus.OPEN.name().equals(sessionStatus)) {
            throw new BadRequestException("Session is not open for booking");
        }

        assertBookingWindowOpen(session);

        if (appointmentRepository.existsBySessionIdAndPatientIdAndStatusNot(
                session.getId(), patient.getId(), AppointmentStatus.CANCELLED.name()
        )) {
            throw new ConflictException("Patient already has an active appointment in this session");
        }

        if (session.getLastNumberIssued() >= session.getMaxPatients()) {
            throw new ConflictException("Session is fully booked");
        }

        short nextNumber = (short) (session.getLastNumberIssued() + 1);
        session.setLastNumberIssued(nextNumber);
        channelSessionRepository.save(session);

        User bookedBy = userRepository.findById(bookedByUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Appointment appointment = Appointment.builder()
                .bookingReference(generateBookingReference())
                .session(session)
                .patient(patient)
                .appointmentNumber(nextNumber)
                .reasonEnc(aesGcmService.encrypt(reason))
                .status(AppointmentStatus.BOOKED.name())
                .paymentStatus(PaymentStatus.PENDING.name())
                .feeAmount(session.getFeeLkr())
                .bookedBy(bookedBy)
                .bookedAt(OffsetDateTime.now())
                .build();

        try {
            Appointment saved = appointmentRepository.saveAndFlush(appointment);
            Appointment details = appointmentRepository.findByIdWithDetails(saved.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
            broadcastQueue(session);
            boolean includeReason = bookedByUserId.equals(patient.getUser().getId());
            return appointmentMapper.toResponse(details, includeReason);
        } catch (DataIntegrityViolationException ex) {
            throw bookingConflict(ex);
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

    private void assertBookingWindowOpen(ChannelSession session) {
        LocalDateTime sessionStart = LocalDateTime.of(session.getSessionDate(), session.getStartTime());
        LocalDateTime now = LocalDateTime.now();
        long closeMinutes = SessionType.PHYSICAL.name().equals(session.getSessionType()) ? 60 : 30;
        LocalDateTime closesAt = sessionStart.minusMinutes(closeMinutes);
        if (!now.isBefore(closesAt)) {
            throw new BadRequestException(
                    "Booking closed for this session (closes "
                            + closeMinutes
                            + " minutes before start)"
            );
        }
    }

    private String generateBookingReference() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        for (int i = 0; i < 8; i++) {
            String candidate = "MC" + datePart + String.format("%04d", RANDOM.nextInt(10_000));
            if (!appointmentRepository.existsByBookingReference(candidate)) {
                return candidate;
            }
        }
        return "MC" + datePart + System.currentTimeMillis() % 100_000;
    }

    private ConflictException bookingConflict(DataIntegrityViolationException ex) {
        String message = ex.getMostSpecificCause() != null
                ? ex.getMostSpecificCause().getMessage()
                : ex.getMessage();
        if (message != null && message.contains("uq_appt_active_patient")) {
            return new ConflictException("Patient already has an active appointment in this session");
        }
        if (message != null && (message.contains("uq_appt_session_number")
                || message.contains("appointment_number"))) {
            return new ConflictException("Appointment number conflict; please retry");
        }
        return new ConflictException("Appointment conflicts with an existing record");
    }

    private void assertDoctorOwns(ChannelSession session, UserPrincipal principal) {
        Doctor caller = doctorRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new AccessDeniedException("Insufficient permissions"));
        if (!caller.getId().equals(session.getDoctor().getId())) {
            throw new AccessDeniedException("Insufficient permissions");
        }
    }

    private boolean isOwner(Appointment appointment, UserPrincipal principal) {
        return appointment.getPatient().getUser().getId().equals(principal.getId());
    }

    private boolean hasAuthority(UserPrincipal principal, String authority) {
        return principal.getAuthorities().stream()
                .anyMatch(a -> authority.equals(a.getAuthority()));
    }

    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BadRequestException("fromDate must be on or before toDate");
        }
    }

    private Sort defaultSort() {
        // Ordering is defined in repository JPQL (session date/time, number)
        return Sort.unsorted();
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
