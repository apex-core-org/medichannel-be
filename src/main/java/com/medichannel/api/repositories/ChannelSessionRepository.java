package com.medichannel.api.repositories;

import com.medichannel.api.entities.ChannelSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface ChannelSessionRepository extends JpaRepository<ChannelSession, Long> {

    boolean existsByDoctor_Id(Long doctorId);

    long countByDoctor_IdAndSessionType(Long doctorId, String sessionType);

    @EntityGraph(attributePaths = {"doctor", "doctor.specialisation", "room"})
    @Query("""
            SELECT s FROM ChannelSession s
            JOIN s.doctor d
            JOIN d.specialisation sp
            WHERE (:#{#date == null} = true OR s.sessionDate = :date)
              AND (:#{#fromDate == null} = true OR s.sessionDate >= :fromDate)
              AND (:#{#toDate == null} = true OR s.sessionDate <= :toDate)
              AND (:#{#sessionType == null} = true OR s.sessionType = :sessionType)
              AND (:#{#doctorId == null} = true OR d.id = :doctorId)
              AND (:#{#specialisationId == null} = true OR sp.id = :specialisationId)
              AND (:#{#status == null} = true OR s.status = :status)
            """)
    Page<ChannelSession> search(
            @Param("date") LocalDate date,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("sessionType") String sessionType,
            @Param("doctorId") Long doctorId,
            @Param("specialisationId") Long specialisationId,
            @Param("status") String status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"doctor", "doctor.specialisation", "room"})
    @Query("SELECT s FROM ChannelSession s WHERE s.id = :id")
    Optional<ChannelSession> findByIdWithDetails(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ChannelSession s WHERE s.id = :id")
    Optional<ChannelSession> findByIdForUpdate(@Param("id") Long id);
}
