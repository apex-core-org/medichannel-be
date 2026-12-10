package com.medichannel.api.services;

import com.medichannel.api.dto.request.channelsession.CancelChannelSessionRequest;
import com.medichannel.api.dto.request.channelsession.CreateChannelSessionRequest;
import com.medichannel.api.dto.request.channelsession.DelayChannelSessionRequest;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.channelsession.ChannelSessionResponse;
import com.medichannel.api.entities.ChannelSession;
import com.medichannel.api.entities.Doctor;
import com.medichannel.api.entities.Room;
import com.medichannel.api.entities.Specialisation;
import com.medichannel.api.entities.User;
import com.medichannel.api.enums.SessionStatus;
import com.medichannel.api.enums.SessionType;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.mappers.ChannelSessionMapper;
import com.medichannel.api.repositories.AppointmentRepository;
import com.medichannel.api.repositories.ChannelSessionRepository;
import com.medichannel.api.repositories.DoctorRepository;
import com.medichannel.api.repositories.RoomRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChannelSessionServiceTest {

    @Mock
    private ChannelSessionRepository channelSessionRepository;
    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private DoctorRepository doctorRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private ChannelSessionMapper channelSessionMapper;

    @InjectMocks
    private ChannelSessionService channelSessionService;

    private UserPrincipal managerPrincipal;
    private UserPrincipal doctorPrincipal;
    private User managerUser;
    private Doctor doctor;
    private Room room;
    private Specialisation specialisation;

    @BeforeEach
    void setUp() {
        managerPrincipal = new UserPrincipal(10L, "MANAGER", false, true, List.of("SESSION_WRITE", "SESSION_UPDATE"));
        doctorPrincipal = new UserPrincipal(20L, "DOCTOR", false, true, List.of("QUEUE_WRITE", "QUEUE_UPDATE"));

        managerUser = User.builder().id(10L).build();
        User doctorUser = User.builder().id(20L).build();
        specialisation = Specialisation.builder().id(1L).name("General Medicine").build();
        doctor = Doctor.builder()
                .id(5L)
                .user(doctorUser)
                .specialisation(specialisation)
                .displayName("Dr. Nimal Silva")
                .active(true)
                .consultationFee(new BigDecimal("2500.00"))
                .build();
        room = Room.builder().id(3L).roomCode("R101").name("Room 101").active(true).build();
    }

    @Test
    void create_physicalWithoutRoom_throwsBadRequest() {
        CreateChannelSessionRequest request = baseCreateRequest();
        request.setRoomId(null);
        when(doctorRepository.findById(5L)).thenReturn(Optional.of(doctor));

        assertThrows(BadRequestException.class, () -> channelSessionService.create(request, managerPrincipal));
        verify(channelSessionRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_whenOverlap_throwsConflict() {
        CreateChannelSessionRequest request = baseCreateRequest();
        when(doctorRepository.findById(5L)).thenReturn(Optional.of(doctor));
        when(roomRepository.findById(3L)).thenReturn(Optional.of(room));
        when(userRepository.findById(10L)).thenReturn(Optional.of(managerUser));
        when(channelSessionRepository.saveAndFlush(any(ChannelSession.class)))
                .thenThrow(new DataIntegrityViolationException("ex_sessions_doctor_overlap"));

        assertThrows(ConflictException.class, () -> channelSessionService.create(request, managerPrincipal));
    }

    @Test
    void start_whenDoctorDoesNotOwnSession_throwsAccessDenied() {
        ChannelSession session = scheduledSession();
        Doctor otherDoctor = Doctor.builder().id(99L).user(User.builder().id(99L).build()).build();
        when(channelSessionRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(session));
        when(doctorRepository.findByUserId(20L)).thenReturn(Optional.of(otherDoctor));

        assertThrows(AccessDeniedException.class, () -> channelSessionService.start(1L, doctorPrincipal));
    }

    @Test
    void start_whenOwner_movesToInProgress() {
        ChannelSession session = scheduledSession();
        ChannelSessionResponse mapped = ChannelSessionResponse.builder()
                .id(1L)
                .status(SessionStatus.IN_PROGRESS.name())
                .build();

        when(channelSessionRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(session));
        when(doctorRepository.findByUserId(20L)).thenReturn(Optional.of(doctor));
        when(channelSessionRepository.save(session)).thenReturn(session);
        when(appointmentRepository.findBySessionIdWithDetailsOrdered(1L)).thenReturn(List.of());
        when(channelSessionRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(session));
        when(channelSessionMapper.toResponse(session)).thenReturn(mapped);

        ChannelSessionResponse response = channelSessionService.start(1L, doctorPrincipal);

        assertEquals(SessionStatus.IN_PROGRESS.name(), response.getStatus());
        assertEquals(SessionStatus.IN_PROGRESS.name(), session.getStatus());
        verify(appointmentRepository).findBySessionIdWithDetailsOrdered(1L);
    }

    @Test
    void cancel_softCancelsAppointmentsAndWritesAudit() {
        ChannelSession session = scheduledSession();
        CancelChannelSessionRequest request = new CancelChannelSessionRequest();
        request.setReason("Doctor unavailable");
        ChannelSessionResponse mapped = ChannelSessionResponse.builder()
                .id(1L)
                .status(SessionStatus.CANCELLED.name())
                .build();

        when(channelSessionRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(session));
        when(userRepository.findById(10L)).thenReturn(Optional.of(managerUser));
        when(channelSessionRepository.save(session)).thenReturn(session);
        when(appointmentRepository.findBySessionIdWithDetailsOrdered(1L)).thenReturn(List.of());
        when(doctorRepository.findByIdWithDetails(5L)).thenReturn(Optional.of(doctor));
        when(channelSessionRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(session));
        when(appointmentRepository.cancelActiveBySessionId(eq(1L), any(), eq(managerUser), any()))
                .thenReturn(2);
        when(channelSessionMapper.toResponse(session)).thenReturn(mapped);

        ChannelSessionResponse response = channelSessionService.cancel(1L, request, managerPrincipal, "127.0.0.1");

        assertEquals(SessionStatus.CANCELLED.name(), response.getStatus());
        verify(appointmentRepository).cancelActiveBySessionId(eq(1L), any(), eq(managerUser), any());
        verify(auditLogService).record(
                eq(managerPrincipal),
                eq("SESSION_CANCELLED"),
                eq("SESSION"),
                eq(1L),
                eq("127.0.0.1"),
                any()
        );
    }

    @Test
    void delay_addsMinutes() {
        ChannelSession session = scheduledSession();
        session.setDelayMinutes((short) 10);
        DelayChannelSessionRequest request = new DelayChannelSessionRequest();
        request.setDelayMinutes((short) 15);
        ChannelSessionResponse mapped = ChannelSessionResponse.builder()
                .id(1L)
                .delayMinutes((short) 25)
                .build();

        when(channelSessionRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(session));
        when(doctorRepository.findByUserId(10L)).thenReturn(Optional.empty());
        when(channelSessionRepository.save(session)).thenReturn(session);
        when(appointmentRepository.findBySessionIdWithDetailsOrdered(1L)).thenReturn(List.of());
        when(channelSessionRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(session));
        when(channelSessionMapper.toResponse(session)).thenReturn(mapped);

        ChannelSessionResponse response = channelSessionService.delay(1L, request, managerPrincipal, null);

        assertEquals(25, response.getDelayMinutes());
        verify(auditLogService).record(
                eq(managerPrincipal),
                eq("SESSION_DELAYED"),
                eq("SESSION"),
                eq(1L),
                isNull(),
                any()
        );
        verify(appointmentRepository).findBySessionIdWithDetailsOrdered(1L);
    }

    @Test
    void list_capsLimitAtFifty() {
        ChannelSession session = scheduledSession();
        ChannelSessionResponse mapped = ChannelSessionResponse.builder()
                .id(1L)
                .numbersLeft((short) 20)
                .build();

        when(channelSessionRepository.search(
                isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), eq(false), any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(session)));
        when(channelSessionMapper.toResponse(session)).thenReturn(mapped);

        PageResponse<ChannelSessionResponse> page = channelSessionService.list(
                null, null, null, null, null, null, null, null, 999, 0
        );

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(channelSessionRepository).search(
                isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), eq(false), pageableCaptor.capture()
        );
        assertEquals(50, pageableCaptor.getValue().getPageSize());
        assertEquals(50, page.getLimit());
        assertEquals(1, page.getItems().size());
        assertEquals(20, page.getItems().getFirst().getNumbersLeft());
    }

    @Test
    void list_bookableOnly_defaultsFromDateToTodayAndIgnoresStatus() {
        ChannelSession session = scheduledSession();
        ChannelSessionResponse mapped = ChannelSessionResponse.builder()
                .id(1L)
                .build();

        when(channelSessionRepository.search(
                isNull(), eq(LocalDate.now()), isNull(), isNull(), isNull(), isNull(), isNull(), eq(true), any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(session)));
        when(channelSessionMapper.toResponse(session)).thenReturn(mapped);

        PageResponse<ChannelSessionResponse> page = channelSessionService.list(
                null, null, null, null, null, null, "CANCELLED", true, 20, 0
        );

        assertEquals(1, page.getItems().size());
        verify(channelSessionRepository).search(
                isNull(), eq(LocalDate.now()), isNull(), isNull(), isNull(), isNull(), isNull(), eq(true), any(Pageable.class)
        );
    }

    @Test
    void list_bookableOnly_pastDateReturnsEmptyWithoutQuery() {
        PageResponse<ChannelSessionResponse> page = channelSessionService.list(
                LocalDate.now().minusDays(1), null, null, null, null, null, null, true, 20, 0
        );

        assertEquals(0, page.getItems().size());
        assertEquals(0, page.getTotal());
        verify(channelSessionRepository, never()).search(
                any(), any(), any(), any(), any(), any(), any(), anyBoolean(), any(Pageable.class)
        );
    }

    @Test
    void listMine_whenNoDoctorProfile_throwsAccessDenied() {
        when(doctorRepository.findByUserId(20L)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> channelSessionService.listMine(
                doctorPrincipal, null, null, null, null, null, null, null
        ));
    }

    @Test
    void listMine_scopesToCallerDoctor() {
        ChannelSession session = scheduledSession();
        ChannelSessionResponse mapped = ChannelSessionResponse.builder()
                .id(1L)
                .doctorId(5L)
                .build();

        when(doctorRepository.findByUserId(20L)).thenReturn(Optional.of(doctor));
        when(channelSessionRepository.search(
                isNull(), isNull(), isNull(), isNull(), eq(5L), isNull(), isNull(), eq(false), any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(session)));
        when(channelSessionMapper.toResponse(session)).thenReturn(mapped);

        PageResponse<ChannelSessionResponse> page = channelSessionService.listMine(
                doctorPrincipal, null, null, null, null, null, 20, 0
        );

        assertEquals(1, page.getItems().size());
        assertEquals(5L, page.getItems().getFirst().getDoctorId());
        verify(channelSessionRepository).search(
                isNull(), isNull(), isNull(), isNull(), eq(5L), isNull(), isNull(), eq(false), any(Pageable.class)
        );
    }

    private CreateChannelSessionRequest baseCreateRequest() {
        CreateChannelSessionRequest request = new CreateChannelSessionRequest();
        request.setDoctorId(5L);
        request.setRoomId(3L);
        request.setSessionDate(LocalDate.now().plusDays(1));
        request.setStartTime(LocalTime.of(9, 0));
        request.setEndTime(LocalTime.of(12, 0));
        request.setSessionType(SessionType.PHYSICAL.name());
        request.setMaxPatients((short) 20);
        request.setMinutesPerPatient((short) 15);
        request.setFeeLkr(new BigDecimal("2500.00"));
        return request;
    }

    private ChannelSession scheduledSession() {
        return ChannelSession.builder()
                .id(1L)
                .doctor(doctor)
                .room(room)
                .sessionDate(LocalDate.now().plusDays(1))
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
                .createdBy(managerUser)
                .build();
    }
}
