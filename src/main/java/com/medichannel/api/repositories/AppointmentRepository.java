package com.medichannel.api.repositories;

import com.medichannel.api.entities.Appointment;
import com.medichannel.api.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    Optional<Appointment> findByBookingReference(String bookingReference);

    List<Appointment> findByPatientId(Long patientId);

    List<Appointment> findBySessionId(Long sessionId);

    boolean existsByBookingReference(String bookingReference);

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
