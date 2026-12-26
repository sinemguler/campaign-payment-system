package com.example.campaignpaymentsystem.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    @Query(value = """
        SELECT *
        FROM outbox_event
        WHERE status = 'PENDING'
           OR (status = 'PROCESSING' AND locked_until <= :now)
        ORDER BY created_at
        LIMIT :batchSize
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<OutboxEvent> findEventsToClaim(
            @Param("now") LocalDateTime now,
            @Param("batchSize") int batchSize
    );

    @Modifying
    @Query(value = """
        UPDATE outbox_event
        SET status = 'PUBLISHED',
            published_at = :publishedAt,
            claimed_by = NULL,
            locked_until = NULL,
            last_error = NULL
        WHERE id = :id
          AND status = 'PROCESSING'
          AND claimed_by = :instanceId
        """, nativeQuery = true)
    int markAsPublishedIfOwned(
            @Param("id") Long id,
            @Param("instanceId") String instanceId,
            @Param("publishedAt") LocalDateTime publishedAt
    );

    @Modifying
    @Query(value = """
        UPDATE outbox_event
        SET status = CASE
                WHEN retry_count >= 2 THEN 'FAILED'
                ELSE 'PENDING'
            END,
            retry_count = retry_count + 1,
            last_error = :errorMessage,
            claimed_by = NULL,
            locked_until = NULL
        WHERE id = :id
          AND status = 'PROCESSING'
          AND claimed_by = :instanceId
        """, nativeQuery = true)
    int markAsFailedIfOwned(
            @Param("id") Long id,
            @Param("instanceId") String instanceId,
            @Param("errorMessage") String errorMessage
    );
}
