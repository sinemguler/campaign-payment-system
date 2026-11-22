package com.example.campaignpaymentsystem.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ProcessedEventService {

    private final ProcessedEventRepository processedEventRepository;

    @Transactional
    public boolean markAsProcessed(Long eventId, String consumerName){
        int insertedRows = processedEventRepository.insertIfNotExists(eventId, consumerName, LocalDateTime.now());
        return insertedRows == 1;
    }
}
