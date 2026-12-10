package com.medichannel.api.repositories;

import com.medichannel.api.entities.Notice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface NoticeRepository extends JpaRepository<Notice, Long> {

    @EntityGraph(attributePaths = {"createdBy"})
    @Query("""
            SELECT n FROM Notice n
            WHERE (:status IS NULL OR n.status = :status)
            """)
    Page<Notice> search(
            @Param("status") String status,
            Pageable pageable
    );

    @Query("""
            SELECT n FROM Notice n
            WHERE n.status = 'PUBLISHED'
              AND (n.publishFrom IS NULL OR n.publishFrom <= :now)
              AND (n.publishUntil IS NULL OR n.publishUntil >= :now)
            ORDER BY n.createdAt DESC
            """)
    List<Notice> findCurrentlyPublished(@Param("now") OffsetDateTime now);
}
