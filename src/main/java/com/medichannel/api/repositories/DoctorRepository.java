package com.medichannel.api.repositories;

import com.medichannel.api.entities.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    Optional<Doctor> findByUserId(Long userId);

    boolean existsBySlmcRegNumber(String slmcRegNumber);
}
