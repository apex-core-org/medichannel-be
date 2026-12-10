package com.medichannel.api.repositories;

import com.medichannel.api.entities.Feedback;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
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

    @EntityGraph(attributePaths = {
            "appointment", "patient", "patient.user", "doctor", "moderatedBy"
    })
    @Query("""
            SELECT f FROM Feedback f
            WHERE (:status IS NULL OR f.status = :status)
              AND (:doctorId IS NULL OR f.doctor.id = :doctorId)
            """)
    Page<Feedback> search(
            @Param("status") String status,
            @Param("doctorId") Long doctorId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"doctor"})
    @Query("SELECT f FROM Feedback f WHERE f.status = 'APPROVED' ORDER BY f.createdAt DESC")
    List<Feedback> findApprovedPublic();

    @EntityGraph(attributePaths = {
            "appointment", "patient", "patient.user", "doctor", "moderatedBy"
    })
    @Query("SELECT f FROM Feedback f WHERE f.id = :id")
    Optional<Feedback> findByIdWithDetails(@Param("id") Long id);

    @Query(value = """
            SELECT d.id,
                   d.display_name,
                   AVG(f.rating)::numeric AS avg_rating,
                   COUNT(f.id) AS rating_count
            FROM feedback f
            JOIN doctors d ON d.id = f.doctor_id
            JOIN appointments a ON a.id = f.appointment_id
            JOIN sessions s ON s.id = a.session_id
            WHERE f.status = 'APPROVED'
              AND s.session_date >= :from
              AND s.session_date <= :to
            GROUP BY d.id, d.display_name
            ORDER BY avg_rating DESC NULLS LAST, rating_count DESC
            """, nativeQuery = true)
    List<Object[]> averageRatingsByDoctor(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );
}
