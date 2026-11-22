package com.example.campaignpaymentsystem.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, Long> {
    @Modifying
    @Query(value = """
            INSERT INTO processed_event (
                event_id,
                consumer_name,
                processed_at
            )
            VALUES (
                :eventId,
                :consumerName,
                :processedAt
            )
            ON CONFLICT (event_id, consumer_name) DO NOTHING
            """, nativeQuery = true)
    int insertIfNotExists(
            @Param("eventId") Long eventId,
            @Param("consumerName") String consumerName,
            @Param("processedAt") LocalDateTime processedAt
    );
}
