package com.example.campaignpaymentsystem.entity;

import com.example.campaignpaymentsystem.enums.DltReplayStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "dlt_replay_record",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {"dlt_topic", "partition_number", "dlt_offset"}
                )
        }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DltReplayRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dlt_topic", nullable = false)
    private String dltTopic;

    @Column(name = "partition_number", nullable = false)
    private Integer partition;

    @Column(name = "dlt_offset", nullable = false)
    private Long offset;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DltReplayStatus status;

    private LocalDateTime replayedAt;

    private Long replayedOffset;

    @Column(columnDefinition = "TEXT")
    private String lastError;
}
