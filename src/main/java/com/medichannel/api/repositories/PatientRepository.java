package com.medichannel.api.repositories;

import com.medichannel.api.entities.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    boolean existsByNicHash(String nicHash);

    Optional<Patient> findByUserId(Long userId);
}
