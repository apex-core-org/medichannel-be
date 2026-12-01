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

import java.math.BigDecimal;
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
              AND s.sessionDate = COALESCE(:date, s.sessionDate)
              AND s.sessionDate >= COALESCE(:fromDate, s.sessionDate)
              AND s.sessionDate <= COALESCE(:toDate, s.sessionDate)
              AND (:status IS NULL OR a.status = :status)
              AND (:paymentStatus IS NULL OR a.paymentStatus = :paymentStatus)
              AND (:sessionId IS NULL OR s.id = :sessionId)
              AND (:bookingReference IS NULL OR a.bookingReference = :bookingReference)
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
            WHERE s.sessionDate = COALESCE(:date, s.sessionDate)
              AND s.sessionDate >= COALESCE(:fromDate, s.sessionDate)
              AND s.sessionDate <= COALESCE(:toDate, s.sessionDate)
              AND (:status IS NULL OR a.status = :status)
              AND (:paymentStatus IS NULL OR a.paymentStatus = :paymentStatus)
              AND (:sessionId IS NULL OR s.id = :sessionId)
              AND (:bookingReference IS NULL OR a.bookingReference = :bookingReference)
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

    @Query("""
            SELECT COUNT(a) FROM Appointment a
            JOIN a.session s
            WHERE s.sessionDate = :date
              AND a.status <> 'CANCELLED'
            """)
    long countNonCancelledOnDate(@Param("date") LocalDate date);

    @Query("""
            SELECT COUNT(a) FROM Appointment a
            JOIN a.session s
            WHERE s.sessionDate = :date
              AND a.status = 'NO_SHOW'
            """)
    long countNoShowsOnDate(@Param("date") LocalDate date);

    @Query("""
            SELECT COALESCE(SUM(a.feeAmount), 0) FROM Appointment a
            JOIN a.session s
            WHERE s.sessionDate = :date
              AND a.paymentStatus = 'PAID'
            """)
    BigDecimal sumPaidRevenueOnDate(@Param("date") LocalDate date);

    @Query("""
            SELECT s.sessionDate, COUNT(a)
            FROM Appointment a
            JOIN a.session s
            WHERE a.status <> 'CANCELLED'
              AND s.sessionDate >= :from
              AND s.sessionDate <= :to
            GROUP BY s.sessionDate
            ORDER BY s.sessionDate
            """)
    List<Object[]> countAppointmentsPerDay(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    @Query("""
            SELECT s.sessionType, COUNT(a)
            FROM Appointment a
            JOIN a.session s
            WHERE a.status <> 'CANCELLED'
              AND s.sessionDate >= :from
              AND s.sessionDate <= :to
            GROUP BY s.sessionType
            """)
    List<Object[]> countBySessionType(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    @Query("""
            SELECT
              COALESCE(SUM(CASE WHEN a.status = 'NO_SHOW' THEN 1 ELSE 0 END), 0),
              COALESCE(SUM(CASE WHEN a.status IN ('COMPLETED', 'NO_SHOW') THEN 1 ELSE 0 END), 0)
            FROM Appointment a
            JOIN a.session s
            WHERE s.sessionDate >= :from
              AND s.sessionDate <= :to
            """)
    List<Object[]> countNoShowAndSeen(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    @Query(value = """
            SELECT TO_CHAR(DATE_TRUNC('day', a.paid_at AT TIME ZONE 'Asia/Colombo'), 'YYYY-MM-DD') AS period,
                   COALESCE(SUM(a.fee_amount), 0)
            FROM appointments a
            WHERE a.payment_status = 'PAID'
              AND a.paid_at IS NOT NULL
              AND (a.paid_at AT TIME ZONE 'Asia/Colombo')::date >= :from
              AND (a.paid_at AT TIME ZONE 'Asia/Colombo')::date <= :to
            GROUP BY 1
            ORDER BY 1
            """, nativeQuery = true)
    List<Object[]> sumRevenueByDay(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    @Query(value = """
            SELECT TO_CHAR(DATE_TRUNC('month', a.paid_at AT TIME ZONE 'Asia/Colombo'), 'YYYY-MM') AS period,
                   COALESCE(SUM(a.fee_amount), 0)
            FROM appointments a
            WHERE a.payment_status = 'PAID'
              AND a.paid_at IS NOT NULL
              AND (a.paid_at AT TIME ZONE 'Asia/Colombo')::date >= :from
              AND (a.paid_at AT TIME ZONE 'Asia/Colombo')::date <= :to
            GROUP BY 1
            ORDER BY 1
            """, nativeQuery = true)
    List<Object[]> sumRevenueByMonth(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    @Query(value = """
            WITH completed AS (
              SELECT d.id AS doctor_id,
                     d.display_name,
                     COUNT(a.id) AS completed
              FROM doctors d
              JOIN sessions s ON s.doctor_id = d.id
              JOIN appointments a ON a.session_id = s.id
              WHERE a.status = 'COMPLETED'
                AND s.session_date >= :from
                AND s.session_date <= :to
              GROUP BY d.id, d.display_name
            ),
            ratings AS (
              SELECT f.doctor_id,
                     AVG(f.rating) AS avg_rating
              FROM feedback f
              WHERE f.status = 'APPROVED'
              GROUP BY f.doctor_id
            )
            SELECT c.doctor_id,
                   c.display_name,
                   c.completed,
                   r.avg_rating
            FROM completed c
            LEFT JOIN ratings r ON r.doctor_id = c.doctor_id
            ORDER BY c.completed DESC, c.display_name ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<Object[]> findTopDoctors(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("limit") int limit
    );
}
