package com.medichannel.api.repositories;

import com.medichannel.api.entities.Specialisation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpecialisationRepository extends JpaRepository<Specialisation, Long> {

    Optional<Specialisation> findByNameIgnoreCase(String name);
}
