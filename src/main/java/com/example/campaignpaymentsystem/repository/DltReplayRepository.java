package com.example.campaignpaymentsystem.repository;

import com.example.campaignpaymentsystem.entity.DltReplayRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

public interface DltReplayRepository extends JpaRepository<DltReplayRecord, Long> {
    @Modifying
    @Transactional
    @Query(value = """
        INSERT INTO dlt_replay_record (
            dlt_topic,
            partition_number,
            dlt_offset,
            status
        )
        VALUES (
            :dltTopic,
            :partition,
            :offset,
            'IN_PROGRESS'
        )
        ON CONFLICT (dlt_topic, partition_number, dlt_offset)
        DO NOTHING
        """, nativeQuery = true)
    int createReplayRecordIfAbsent(
            @Param("dltTopic") String dltTopic,
            @Param("partition") Integer partition,
            @Param("offset") Long offset
    );

    @Modifying
    @Transactional
    @Query(value = """
        UPDATE dlt_replay_record
        SET status = 'COMPLETED',
            replayed_at = :replayedAt,
            replayed_offset = :replayedOffset,
            last_error = NULL
        WHERE dlt_topic = :dltTopic
          AND partition_number = :partition
          AND dlt_offset = :offset
          AND status = 'IN_PROGRESS'
        """, nativeQuery = true)
    int markAsCompleted(
            @Param("dltTopic") String dltTopic,
            @Param("partition") Integer partition,
            @Param("offset") Long offset,
            @Param("replayedAt") LocalDateTime replayedAt,
            @Param("replayedOffset") Long replayedOffset
    );

    @Modifying
    @Transactional
    @Query(value = """
        UPDATE dlt_replay_record
        SET status = 'FAILED',
            last_error = :errorMessage
        WHERE dlt_topic = :dltTopic
          AND partition_number = :partition
          AND dlt_offset = :offset
          AND status = 'IN_PROGRESS'
        """, nativeQuery = true)
    int markAsFailed(
            @Param("dltTopic") String dltTopic,
            @Param("partition") Integer partition,
            @Param("offset") Long offset,
            @Param("errorMessage") String errorMessage
    );

    @Modifying
    @Transactional
    @Query(value = """
        UPDATE dlt_replay_record
        SET status = 'AMBIGUOUS',
            last_error = :errorMessage
        WHERE dlt_topic = :dltTopic
          AND partition_number = :partition
          AND dlt_offset = :offset
          AND status = 'IN_PROGRESS'
        """, nativeQuery = true)
    int markAsAmbiguous(
            @Param("dltTopic") String dltTopic,
            @Param("partition") Integer partition,
            @Param("offset") Long offset,
            @Param("errorMessage") String errorMessage
    );
}
