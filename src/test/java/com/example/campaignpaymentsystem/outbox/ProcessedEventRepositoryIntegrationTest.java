package com.example.campaignpaymentsystem.outbox;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class ProcessedEventRepositoryIntegrationTest {

    @Container
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:18");

    @Autowired
    private ProcessedEventRepository processedEventRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Test
    void insertIfNotExists_shouldInsertEventWhenItDoesNotExist() {
        int insertedRows = processedEventRepository.insertIfNotExists(
                100L,
                "payment-consumer",
                LocalDateTime.now()
        );

        assertEquals(1, insertedRows);
        assertEquals(1, processedEventRepository.count());

        ProcessedEvent savedEvent = processedEventRepository.findAll().getFirst();

        assertEquals(100L, savedEvent.getEventId());
        assertEquals("payment-consumer", savedEvent.getConsumerName());
    }

    @Test
    void insertIfNotExists_shouldNotInsertDuplicateEvent() {
        int firstInsert = processedEventRepository.insertIfNotExists(
                100L,
                "payment-consumer",
                LocalDateTime.now()
        );

        int secondInsert = processedEventRepository.insertIfNotExists(
                100L,
                "payment-consumer",
                LocalDateTime.now()
        );

        assertEquals(1, firstInsert);
        assertEquals(0, secondInsert);
        assertEquals(1, processedEventRepository.count());
    }

    @Test
    void insertIfNotExists_shouldAllowSameEventForDifferentConsumers() {
        int firstInsert = processedEventRepository.insertIfNotExists(
                100L,
                "payment-consumer",
                LocalDateTime.now()
        );

        int secondInsert = processedEventRepository.insertIfNotExists(
                100L,
                "campaign-consumer",
                LocalDateTime.now()
        );

        assertEquals(1, firstInsert);
        assertEquals(1, secondInsert);
        assertEquals(2, processedEventRepository.count());
    }
}