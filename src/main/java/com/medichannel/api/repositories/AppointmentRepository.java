package com.medichannel.api.repositories;

import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    Optional<Appointment> findByBookingReference(String bookingReference);

    List<Appointment> findByPatientId(Long patientId);

    List<Appointment> findBySessionId(Long sessionId);

    @EntityGraph(attributePaths = {
            "session", "session.doctor", "session.room", "patient", "patient.user"
    })
    @Query("""
            SELECT a FROM Appointment a
            WHERE a.session.id = :sessionId
            ORDER BY a.appointmentNumber ASC
            """)
    List<Appointment> findBySessionIdWithDetailsOrdered(@Param("sessionId") Long sessionId);

    boolean existsByBookingReference(String bookingReference);

    boolean existsBySessionIdAndPatientIdAndStatusNot(Long sessionId, Long patientId, String status);

    @EntityGraph(attributePaths = {
            "session", "session.doctor", "session.room", "patient", "patient.user"
    })
    @Query("""
            SELECT a FROM Appointment a
            JOIN a.session s
            WHERE a.patient.id = :patientId
              AND (:#{#date == null} = true OR s.sessionDate = :date)
              AND (:#{#fromDate == null} = true OR s.sessionDate >= :fromDate)
              AND (:#{#toDate == null} = true OR s.sessionDate <= :toDate)
              AND (:#{#status == null} = true OR a.status = :status)
              AND (:#{#paymentStatus == null} = true OR a.paymentStatus = :paymentStatus)
              AND (:#{#sessionId == null} = true OR s.id = :sessionId)
              AND (:#{#bookingReference == null} = true OR a.bookingReference = :bookingReference)
            ORDER BY s.sessionDate ASC, s.startTime ASC, a.appointmentNumber ASC
            """)
    Page<Appointment> searchOwn(
            @Param("patientId") Long patientId,
            @Param("date") LocalDate date,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("status") String status,
            @Param("paymentStatus") String paymentStatus,
            @Param("sessionId") Long sessionId,
            @Param("bookingReference") String bookingReference,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {
            "session", "session.doctor", "session.room", "patient", "patient.user"
    })
    @Query("""
            SELECT a FROM Appointment a
            JOIN a.session s
            WHERE (:#{#date == null} = true OR s.sessionDate = :date)
              AND (:#{#fromDate == null} = true OR s.sessionDate >= :fromDate)
              AND (:#{#toDate == null} = true OR s.sessionDate <= :toDate)
              AND (:#{#status == null} = true OR a.status = :status)
              AND (:#{#paymentStatus == null} = true OR a.paymentStatus = :paymentStatus)
              AND (:#{#sessionId == null} = true OR s.id = :sessionId)
              AND (:#{#bookingReference == null} = true OR a.bookingReference = :bookingReference)
            ORDER BY s.sessionDate ASC, s.startTime ASC, a.appointmentNumber ASC
            """)
    Page<Appointment> searchAll(
            @Param("date") LocalDate date,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("status") String status,
            @Param("paymentStatus") String paymentStatus,
            @Param("sessionId") Long sessionId,
            @Param("bookingReference") String bookingReference,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {
            "session", "session.doctor", "session.room", "patient", "patient.user", "bookedBy", "cancelledBy"
    })
    @Query("SELECT a FROM Appointment a WHERE a.id = :id")
    Optional<Appointment> findByIdWithDetails(@Param("id") Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Appointment a
            SET a.status = 'CANCELLED',
                a.cancelledAt = :cancelledAt,
                a.cancelledBy = :cancelledBy,
                a.cancelReason = :cancelReason
            WHERE a.session.id = :sessionId
              AND a.status <> 'CANCELLED'
            """)
    int cancelActiveBySessionId(
            @Param("sessionId") Long sessionId,
            @Param("cancelledAt") OffsetDateTime cancelledAt,
            @Param("cancelledBy") User cancelledBy,
            @Param("cancelReason") String cancelReason
    );
}
