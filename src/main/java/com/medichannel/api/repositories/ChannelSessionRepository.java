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
import java.util.List;
import java.util.Optional;

public interface ChannelSessionRepository extends JpaRepository<ChannelSession, Long> {

    boolean existsByDoctor_Id(Long doctorId);

    long countByDoctor_IdAndSessionType(Long doctorId, String sessionType);

    // COALESCE avoids PostgreSQL "could not determine data type" on null LocalDate binds.
    @EntityGraph(attributePaths = {"doctor", "doctor.specialisation", "room"})
    @Query("""
            SELECT s FROM ChannelSession s
            JOIN s.doctor d
            JOIN d.specialisation sp
            WHERE s.sessionDate = COALESCE(:date, s.sessionDate)
              AND s.sessionDate >= COALESCE(:fromDate, s.sessionDate)
              AND s.sessionDate <= COALESCE(:toDate, s.sessionDate)
              AND (:sessionType IS NULL OR s.sessionType = :sessionType)
              AND (:doctorId IS NULL OR d.id = :doctorId)
              AND (:specialisationId IS NULL OR sp.id = :specialisationId)
              AND (
                    (:bookableOnly = true AND s.status IN ('SCHEDULED', 'OPEN'))
                 OR (:bookableOnly = false AND (:status IS NULL OR s.status = :status))
              )
            """)
    Page<ChannelSession> search(
            @Param("date") LocalDate date,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("sessionType") String sessionType,
            @Param("doctorId") Long doctorId,
            @Param("specialisationId") Long specialisationId,
            @Param("status") String status,
            @Param("bookableOnly") boolean bookableOnly,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"doctor", "doctor.specialisation", "room"})
    @Query("SELECT s FROM ChannelSession s WHERE s.id = :id")
    Optional<ChannelSession> findByIdWithDetails(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ChannelSession s WHERE s.id = :id")
    Optional<ChannelSession> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"doctor", "doctor.specialisation", "room"})
    @Query("""
            SELECT s FROM ChannelSession s
            WHERE s.sessionDate = :date
            ORDER BY s.startTime ASC
            """)
    List<ChannelSession> findBySessionDateOrdered(@Param("date") LocalDate date);
}
