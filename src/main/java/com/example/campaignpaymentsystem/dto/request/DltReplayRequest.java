package com.example.campaignpaymentsystem.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DltReplayRequest(
        @NotBlank(message = "DLT topic cannot be empty")
        String dltTopic,

        @NotNull(message = "Partition is required")
        @Min(value = 0, message = "Partition cannot be negative")
        Integer partition,

        @NotNull(message = "Offset is required")
        @Min(value = 0, message = "Offset cannot be negative")
        Long offset
) {
}
