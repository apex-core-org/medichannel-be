package com.medichannel.api.repositories;

import com.medichannel.api.entities.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    Optional<Doctor> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    boolean existsBySlmcRegNumber(String slmcRegNumber);

    Optional<Doctor> findBySlmcRegNumber(String slmcRegNumber);

    @Query("""
            SELECT d FROM Doctor d
            JOIN FETCH d.user
            JOIN FETCH d.specialisation
            WHERE (:active IS NULL OR d.active = :active)
              AND (:specialisationId IS NULL OR d.specialisation.id = :specialisationId)
              AND (:hasName = false OR LOWER(d.displayName) LIKE LOWER(CONCAT('%', :name, '%')))
            ORDER BY d.displayName
            """)
    List<Doctor> findFiltered(
            @Param("active") Boolean active,
            @Param("specialisationId") Long specialisationId,
            @Param("hasName") boolean hasName,
            @Param("name") String name
    );

    @Query("""
            SELECT d FROM Doctor d
            JOIN FETCH d.user
            JOIN FETCH d.specialisation
            WHERE d.id = :id
            """)
    Optional<Doctor> findByIdWithDetails(@Param("id") Long id);
}
