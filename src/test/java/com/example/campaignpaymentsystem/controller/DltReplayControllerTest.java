
package com.example.campaignpaymentsystem.controller;

import com.example.campaignpaymentsystem.dto.request.DltReplayRequest;
import com.example.campaignpaymentsystem.service.DltReplayService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc(addFilters = false)
class DltReplayControllerTest {

    @Mock
    private DltReplayService dltReplayService;

    @InjectMocks
    private DltReplayController dltReplayController;

    @Test
    void shouldReplayMessageSuccessfully() {

        DltReplayRequest request = new DltReplayRequest(
                "payment-created-topic-dlt",
                0,
                10L
        );

        ResponseEntity<String> response =
                dltReplayController.replay(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertEquals(
                "DLT message replay initiated successfully",
                response.getBody()
        );

        verify(dltReplayService, times(1))
                .replay("payment-created-topic-dlt", 0, 10L);
    }

    @Test
    void shouldPropagateExceptionWhenReplayFails() {

        DltReplayRequest request = new DltReplayRequest(
                "payment-created-topic-dlt",
                0,
                10L
        );

        doThrow(new RuntimeException("Replay failed"))
                .when(dltReplayService)
                .replay("payment-created-topic-dlt", 0, 10L);

        assertThrows(
                RuntimeException.class,
                () -> dltReplayController.replay(request)
        );

        verify(dltReplayService, times(1))
                .replay("payment-created-topic-dlt", 0, 10L);
    }
}

