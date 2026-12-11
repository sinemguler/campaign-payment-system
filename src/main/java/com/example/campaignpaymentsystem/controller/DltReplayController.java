package com.example.campaignpaymentsystem.controller;

import com.example.campaignpaymentsystem.dto.request.DltReplayRequest;
import com.example.campaignpaymentsystem.service.DltReplayService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dlt")
@RequiredArgsConstructor
public class DltReplayController {

    private final DltReplayService dltReplayService;

    @Operation(
            summary = "Replay a dead-letter topic message",
            description = "Requires ADMIN role. Re-publishes a message from the specified DLT topic, partition, and offset for reprocessing."
    )
    @PostMapping("/replay")
    public ResponseEntity<String> replay(@Valid @RequestBody DltReplayRequest request){
        dltReplayService.replay(
                request.dltTopic(),
                request.partition(),
                request.offset()
        );

        return ResponseEntity.ok("DLT message replay initiated successfully");
    }

}
