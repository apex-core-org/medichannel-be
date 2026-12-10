package com.medichannel.api.repositories;

import com.medichannel.api.entities.Consultation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConsultationRepository extends JpaRepository<Consultation, Long> {

    Optional<Consultation> findByAppointmentId(Long appointmentId);

    boolean existsByAppointmentId(Long appointmentId);

    @EntityGraph(attributePaths = {
            "appointment", "appointment.session", "appointment.patient", "appointment.patient.user",
            "doctor", "doctor.user"
    })
    @Query("SELECT c FROM Consultation c WHERE c.id = :id")
    Optional<Consultation> findByIdWithDetails(@Param("id") Long id);

    @EntityGraph(attributePaths = {
            "appointment", "appointment.session", "appointment.patient", "appointment.patient.user",
            "doctor", "doctor.user"
    })
    @Query("SELECT c FROM Consultation c WHERE c.appointment.id = :appointmentId")
    Optional<Consultation> findByAppointmentIdWithDetails(@Param("appointmentId") Long appointmentId);

    @EntityGraph(attributePaths = {
            "appointment", "appointment.session", "appointment.patient", "appointment.patient.user",
            "doctor", "doctor.user"
    })
    @Query("""
            SELECT c FROM Consultation c
            WHERE c.appointment.patient.user.id = :userId
              AND c.status = 'ENDED'
            ORDER BY c.endedAt DESC, c.id DESC
            """)
    List<Consultation> findEndedByPatientUserId(@Param("userId") Long userId);

    @EntityGraph(attributePaths = {
            "appointment", "appointment.session", "appointment.patient", "appointment.patient.user",
            "doctor", "doctor.user"
    })
    @Query("""
            SELECT c FROM Consultation c
            WHERE c.appointment.patient.user.id = :userId
              AND c.status = 'ACTIVE'
            ORDER BY c.startedAt DESC
            """)
    List<Consultation> findActiveByPatientUserId(@Param("userId") Long userId);
}
