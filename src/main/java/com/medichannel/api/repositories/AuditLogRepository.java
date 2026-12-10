package com.medichannel.api.repositories;

import com.medichannel.api.entities.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByActionAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            String action,
            OffsetDateTime from,
            OffsetDateTime toExclusive
    );

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            OffsetDateTime from,
            OffsetDateTime toExclusive
    );

    @Query("""
            SELECT a.action, COUNT(a)
            FROM AuditLog a
            WHERE a.createdAt >= :fromTs AND a.createdAt < :toTs
            GROUP BY a.action
            ORDER BY COUNT(a) DESC
            """)
    List<Object[]> countGroupedByActionBetween(
            @Param("fromTs") OffsetDateTime fromTs,
            @Param("toTs") OffsetDateTime toTs
    );

    @EntityGraph(attributePaths = {"user"})
    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:#{#action == null} = true OR a.action = :action)
              AND (:#{#entityType == null} = true OR a.entityType = :entityType)
              AND (:#{#userId == null} = true OR a.user.id = :userId)
              AND a.createdAt >= :fromTs
              AND a.createdAt < :toTs
            """)
    Page<AuditLog> search(
            @Param("action") String action,
            @Param("entityType") String entityType,
            @Param("userId") Long userId,
            @Param("fromTs") OffsetDateTime fromTs,
            @Param("toTs") OffsetDateTime toTs,
            Pageable pageable
    );
}
