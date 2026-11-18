package com.medichannel.api.repositories;

import com.medichannel.api.entities.Manager;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ManagerRepository extends JpaRepository<Manager, Long> {

    Optional<Manager> findByUserId(Long userId);

    boolean existsByUserId(Long userId);
}
