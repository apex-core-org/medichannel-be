package com.medichannel.api.repositories;

import com.medichannel.api.entities.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    Optional<Appointment> findByBookingReference(String bookingReference);

    List<Appointment> findByPatientId(Long patientId);

    List<Appointment> findBySessionId(Long sessionId);

    boolean existsByBookingReference(String bookingReference);
}
