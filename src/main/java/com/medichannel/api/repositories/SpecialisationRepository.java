package com.medichannel.api.repositories;

import com.medichannel.api.entities.Specialisation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SpecialisationRepository extends JpaRepository<Specialisation, Long> {

    Optional<Specialisation> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    @Query("""
            SELECT s FROM Specialisation s
            WHERE (:active IS NULL OR s.active = :active)
              AND (:hasName = false OR LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%')))
            ORDER BY s.name
            """)
    List<Specialisation> findFiltered(
            @Param("active") Boolean active,
            @Param("hasName") boolean hasName,
            @Param("name") String name
    );
}
