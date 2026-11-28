package com.medichannel.api.repositories;

import com.medichannel.api.entities.Patient;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    boolean existsByNicHash(String nicHash);

    boolean existsByPhoneHash(String phoneHash);

    @EntityGraph(attributePaths = "user")
    Optional<Patient> findByNicHash(String nicHash);

    @EntityGraph(attributePaths = "user")
    Optional<Patient> findByPhoneHash(String phoneHash);

    Optional<Patient> findByUserId(Long userId);
}
