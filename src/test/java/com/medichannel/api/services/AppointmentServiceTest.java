package com.medichannel.api.services;

import com.medichannel.api.dto.request.appointment.BookAppointmentRequest;
import com.medichannel.api.dto.request.appointment.CancelAppointmentRequest;
import com.medichannel.api.dto.request.appointment.RecordPaymentRequest;
import com.medichannel.api.dto.response.appointment.AppointmentResponse;
import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.ChannelSession;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.entities.Room;
import com.medichannel.api.entities.User;
import com.medichannel.api.enums.AppointmentStatus;
import com.medichannel.api.enums.PaymentStatus;
import com.medichannel.api.enums.SessionStatus;
import com.medichannel.api.enums.SessionType;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.mappers.AppointmentMapper;
import com.medichannel.api.repositories.AppointmentRepository;
import com.medichannel.api.repositories.ChannelSessionRepository;
import com.medichannel.api.repositories.DoctorRepository;
import com.medichannel.api.repositories.PatientRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.security.crypto.AesGcmService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @BeforeAll
    static void useColomboTimezone() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Colombo"));
    }

    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private ChannelSessionRepository channelSessionRepository;
    @Mock
    private DoctorRepository doctorRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AesGcmService aesGcmService;
    @Mock
    private AppointmentMapper appointmentMapper;

    @InjectMocks
    private AppointmentService appointmentService;

    private UserPrincipal patientPrincipal;
    private UserPrincipal otherPrincipal;
    private UserPrincipal doctorPrincipal;
    private User patientUser;
    private Patient patient;
    private Doctor doctor;
    private ChannelSession physicalSession;
    private Appointment bookedAppointment;

    @BeforeEach
    void setUp() {
        patientPrincipal = new UserPrincipal(10L, "CUSTOMER", false, true, List.of(
                "APPOINTMENT_WRITE", "APPOINTMENT_READ", "APPOINTMENT_UPDATE"
        ));
        otherPrincipal = new UserPrincipal(99L, "CUSTOMER", false, true, List.of(
                "APPOINTMENT_READ"
        ));
        doctorPrincipal = new UserPrincipal(20L, "DOCTOR", false, true, List.of(
                "QUEUE_READ", "QUEUE_WRITE"
        ));

        patientUser = User.builder().id(10L).build();
        patient = Patient.builder().id(1L).user(patientUser).build();

        doctor = Doctor.builder().id(5L).displayName("Dr. Nimal Silva").build();
        Room room = Room.builder().id(3L).roomCode("R101").name("Room 101").active(true).build();

        physicalSession = ChannelSession.builder()
                .id(100L)
                .doctor(doctor)
                .room(room)
                .sessionDate(LocalDate.now().plusDays(2))
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(12, 0))
                .sessionType(SessionType.PHYSICAL.name())
                .maxPatients((short) 20)
                .minutesPerPatient((short) 15)
                .feeLkr(new BigDecimal("2500.00"))
                .status(SessionStatus.SCHEDULED.name())
                .delayMinutes((short) 0)
                .lastNumberIssued((short) 0)
                .nowServingNumber((short) 0)
                .build();

        bookedAppointment = Appointment.builder()
                .id(50L)
                .bookingReference("MC-TEST-0001")
                .session(physicalSession)
                .patient(patient)
                .appointmentNumber((short) 1)
                .reasonEnc("enc-reason")
                .status(AppointmentStatus.BOOKED.name())
                .paymentStatus(PaymentStatus.PENDING.name())
                .feeAmount(new BigDecimal("2500.00"))
                .bookedBy(patientUser)
                .build();
    }

    @Test
    void book_success_issuesNumberAndEncryptsReason() {
        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setSessionId(100L);
        request.setReason("Chest pain");

        when(patientRepository.findByUserId(10L)).thenReturn(Optional.of(patient));
        when(channelSessionRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(physicalSession));
        when(appointmentRepository.existsBySessionIdAndPatientIdAndStatusNot(100L, 1L, "CANCELLED"))
                .thenReturn(false);
        when(userRepository.findById(10L)).thenReturn(Optional.of(patientUser));
        when(aesGcmService.encrypt("Chest pain")).thenReturn("enc-reason");
        when(appointmentRepository.existsByBookingReference(anyString())).thenReturn(false);
        when(appointmentRepository.saveAndFlush(any(Appointment.class))).thenAnswer(inv -> {
            Appointment a = inv.getArgument(0);
            a.setId(50L);
            return a;
        });
        when(appointmentRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(bookedAppointment));
        when(appointmentMapper.toResponse(bookedAppointment, true))
                .thenReturn(AppointmentResponse.builder().id(50L).appointmentNumber((short) 1).reason("Chest pain").build());

        AppointmentResponse response = appointmentService.book(request, patientPrincipal);

        assertEquals(1, response.getAppointmentNumber());
        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository).saveAndFlush(captor.capture());
        assertEquals("enc-reason", captor.getValue().getReasonEnc());
        assertEquals((short) 1, physicalSession.getLastNumberIssued());
        verify(channelSessionRepository).save(physicalSession);
    }

    @Test
    void book_whenSessionFull_throwsConflict() {
        physicalSession.setLastNumberIssued((short) 20);
        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setSessionId(100L);
        request.setReason("Test");

        when(patientRepository.findByUserId(10L)).thenReturn(Optional.of(patient));
        when(channelSessionRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(physicalSession));
        when(appointmentRepository.existsBySessionIdAndPatientIdAndStatusNot(100L, 1L, "CANCELLED"))
                .thenReturn(false);

        assertThrows(ConflictException.class, () -> appointmentService.book(request, patientPrincipal));
        verify(appointmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void book_whenDuplicateActive_throwsConflict() {
        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setSessionId(100L);
        request.setReason("Test");

        when(patientRepository.findByUserId(10L)).thenReturn(Optional.of(patient));
        when(channelSessionRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(physicalSession));
        when(appointmentRepository.existsBySessionIdAndPatientIdAndStatusNot(100L, 1L, "CANCELLED"))
                .thenReturn(true);

        assertThrows(ConflictException.class, () -> appointmentService.book(request, patientPrincipal));
    }

    @Test
    void book_whenWindowClosed_throwsBadRequest() {
        physicalSession.setSessionDate(LocalDate.now());
        physicalSession.setStartTime(LocalTime.now().plusMinutes(30));
        BookAppointmentRequest request = new BookAppointmentRequest();
        request.setSessionId(100L);
        request.setReason("Test");

        when(patientRepository.findByUserId(10L)).thenReturn(Optional.of(patient));
        when(channelSessionRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(physicalSession));

        assertThrows(BadRequestException.class, () -> appointmentService.book(request, patientPrincipal));
    }

    @Test
    void cancel_whenUnpaidAndFarEnough_succeeds() {
        CancelAppointmentRequest request = new CancelAppointmentRequest();
        request.setReason("Cannot attend");

        when(appointmentRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(bookedAppointment));
        when(userRepository.findById(10L)).thenReturn(Optional.of(patientUser));
        when(appointmentRepository.save(bookedAppointment)).thenReturn(bookedAppointment);
        when(appointmentMapper.toResponse(bookedAppointment, true))
                .thenReturn(AppointmentResponse.builder().id(50L).status("CANCELLED").build());

        AppointmentResponse response = appointmentService.cancel(50L, request, patientPrincipal);

        assertEquals("CANCELLED", response.getStatus());
        assertEquals(AppointmentStatus.CANCELLED.name(), bookedAppointment.getStatus());
    }

    @Test
    void cancel_whenPaid_throwsBadRequest() {
        bookedAppointment.setPaymentStatus(PaymentStatus.PAID.name());
        when(appointmentRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(bookedAppointment));

        assertThrows(BadRequestException.class,
                () -> appointmentService.cancel(50L, new CancelAppointmentRequest(), patientPrincipal));
    }

    @Test
    void getById_otherCustomer_throwsAccessDenied() {
        when(appointmentRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(bookedAppointment));

        assertThrows(AccessDeniedException.class, () -> appointmentService.getById(50L, otherPrincipal));
    }

    @Test
    void checkIn_physicalBooked_setsArrived() {
        when(appointmentRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(bookedAppointment));
        when(appointmentRepository.save(bookedAppointment)).thenReturn(bookedAppointment);
        when(appointmentMapper.toResponse(bookedAppointment, false))
                .thenReturn(AppointmentResponse.builder().id(50L).status("ARRIVED").build());

        AppointmentResponse response = appointmentService.checkIn(50L);

        assertEquals("ARRIVED", response.getStatus());
        assertEquals(AppointmentStatus.ARRIVED.name(), bookedAppointment.getStatus());
    }

    @Test
    void checkIn_online_throwsBadRequest() {
        physicalSession.setSessionType(SessionType.ONLINE.name());
        physicalSession.setRoom(null);
        when(appointmentRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(bookedAppointment));

        assertThrows(BadRequestException.class, () -> appointmentService.checkIn(50L));
    }

    @Test
    void recordPayment_paidWithoutMethod_throwsBadRequest() {
        RecordPaymentRequest request = new RecordPaymentRequest();
        request.setPaymentStatus("PAID");

        when(appointmentRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(bookedAppointment));

        assertThrows(BadRequestException.class, () -> appointmentService.recordPayment(50L, request));
    }

    @Test
    void recordPayment_paidWithCash_succeeds() {
        RecordPaymentRequest request = new RecordPaymentRequest();
        request.setPaymentStatus("PAID");
        request.setPaymentMethod("CASH");

        when(appointmentRepository.findByIdWithDetails(50L)).thenReturn(Optional.of(bookedAppointment));
        when(appointmentRepository.save(bookedAppointment)).thenReturn(bookedAppointment);
        when(appointmentMapper.toResponse(eq(bookedAppointment), eq(false)))
                .thenReturn(AppointmentResponse.builder()
                        .id(50L)
                        .paymentStatus("PAID")
                        .paymentMethod("CASH")
                        .reason(null)
                        .build());

        AppointmentResponse response = appointmentService.recordPayment(50L, request);

        assertEquals("PAID", response.getPaymentStatus());
        assertEquals("CASH", response.getPaymentMethod());
        assertNull(response.getReason());
        assertEquals(PaymentStatus.PAID.name(), bookedAppointment.getPaymentStatus());
    }

    @Test
    void listForDoctorSession_whenOwner_returnsAppointmentsWithReason() {
        AppointmentResponse mapped = AppointmentResponse.builder()
                .id(50L)
                .appointmentNumber((short) 1)
                .patientName("Asha Perera")
                .reason("Chest pain")
                .build();

        when(channelSessionRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(physicalSession));
        when(doctorRepository.findByUserId(20L)).thenReturn(Optional.of(doctor));
        when(appointmentRepository.findBySessionIdWithDetailsOrdered(100L))
                .thenReturn(List.of(bookedAppointment));
        when(appointmentMapper.toResponse(bookedAppointment, true)).thenReturn(mapped);

        List<AppointmentResponse> responses = appointmentService.listForDoctorSession(100L, doctorPrincipal);

        assertEquals(1, responses.size());
        assertEquals("Chest pain", responses.getFirst().getReason());
        verify(appointmentMapper).toResponse(bookedAppointment, true);
    }

    @Test
    void listForDoctorSession_whenOtherDoctor_throwsAccessDenied() {
        Doctor otherDoctor = Doctor.builder().id(99L).displayName("Other").build();
        when(channelSessionRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(physicalSession));
        when(doctorRepository.findByUserId(20L)).thenReturn(Optional.of(otherDoctor));

        assertThrows(AccessDeniedException.class,
                () -> appointmentService.listForDoctorSession(100L, doctorPrincipal));
        verify(appointmentRepository, never()).findBySessionIdWithDetailsOrdered(any());
    }
}
