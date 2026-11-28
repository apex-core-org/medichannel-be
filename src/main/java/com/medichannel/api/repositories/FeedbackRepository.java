package com.medichannel.api.repositories;

import com.medichannel.api.entities.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    Optional<Feedback> findByAppointmentId(Long appointmentId);

    List<Feedback> findByDoctorIdAndStatus(Long doctorId, String status);

    List<Feedback> findByPatientIdOrderByCreatedAtDesc(Long patientId);

    @Query("""
            SELECT DISTINCT f FROM Feedback f
            JOIN FETCH f.appointment a
            JOIN FETCH a.session
            JOIN FETCH f.patient p
            LEFT JOIN FETCH p.user
            JOIN FETCH f.doctor
            WHERE f.doctor.id = :doctorId
            ORDER BY f.createdAt DESC
            """)
    List<Feedback> findByDoctorIdWithDetails(@Param("doctorId") Long doctorId);

    @Query("""
            SELECT DISTINCT f FROM Feedback f
            JOIN FETCH f.appointment a
            JOIN FETCH a.session
            JOIN FETCH f.patient p
            LEFT JOIN FETCH p.user
            JOIN FETCH f.doctor
            WHERE f.patient.id = :patientId
            ORDER BY f.createdAt DESC
            """)
    List<Feedback> findByPatientIdWithDetails(@Param("patientId") Long patientId);

    boolean existsByAppointmentId(Long appointmentId);
}
