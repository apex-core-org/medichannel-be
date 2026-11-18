package com.medichannel.api.repositories;

import com.medichannel.api.entities.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    Optional<Feedback> findByAppointmentId(Long appointmentId);

    List<Feedback> findByDoctorIdAndStatus(Long doctorId, String status);

    boolean existsByAppointmentId(Long appointmentId);
}
