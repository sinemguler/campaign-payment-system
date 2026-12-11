# Campaign Payment System

![CI](https://github.com/sinemguler/campaign-payment-system/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-231F20?logo=apachekafka&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white)

A Java 21 and Spring Boot backend application for managing customers, campaigns, campaign participation, and payment operations.

The project focuses on reliable event-driven communication, data consistency, idempotent message processing, caching, and failure recovery.

## Overview

Campaign Payment System provides RESTful APIs for customer management, campaign operations, campaign participation, and payment management.

The application combines synchronous REST API operations with asynchronous event-driven communication using Apache Kafka. It follows a layered architecture consisting of Controller, Service, Repository, and Mapper components.

## Technologies

| Category | Technologies |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4 |
| Build Tool | Maven |
| Database | PostgreSQL |
| Caching | Redis |
| Messaging | Apache Kafka |
| ORM | Spring Data JPA / Hibernate |
| API Documentation | Springdoc OpenAPI / Swagger UI |
| Security | Spring Security, HTTP Basic Authentication, BCrypt |
| Testing | JUnit 5, Mockito, Spring Boot Test, Testcontainers |
| Code Coverage | JaCoCo |
| CI/CD | GitHub Actions |
| Containerization | Docker, Docker Compose |

## Features

### Customer Management
- Create, retrieve, update, and delete customers.
- Validate customer information.
- Enforce unique email and phone number constraints.

### Campaign Management
- Create, retrieve, update, and delete campaigns.
- Define minimum and maximum age eligibility criteria.
- Manage campaign activation status.

### Campaign Participation
- Allow customers to join campaigns.
- Validate customer eligibility.
- Prevent duplicate customer-campaign participation.

### Payment Management
- Create and manage payment records.
- Provide REST endpoints for payment operations.

### Caching
- Use Redis to cache frequently accessed campaign data.
- Configure a 10-minute cache expiration time.

## Architecture

The application combines a layered architecture with asynchronous event-driven communication.

```mermaid
flowchart TD
    A[REST API / Controllers] --> B[Service Layer]
    B --> C[Repository Layer]
    C --> D[(PostgreSQL)]
    B <--> E[(Redis Cache)]
    D --> F[Outbox Publisher]
    F --> G[Apache Kafka]
    G --> H[Event Consumers]
    H --> I[(Processed Events)]
    H -->|Repeated processing failures| J[Dead Letter Topic]
    J --> K[Admin DLT Replay API]
    K --> G
```

### Layered Architecture
- **Controller:** Handles incoming HTTP requests and returns API responses.
- **Service:** Implements business rules and coordinates application operations.
- **Repository:** Handles database access through Spring Data JPA.
- **Mapper:** Handles conversions between entities and DTOs.

### Data Storage and Caching
- **PostgreSQL:** Stores persistent application data, including customers, campaigns, payments, and event records.
- **Redis:** Caches frequently accessed campaign data to reduce repeated database reads.

## Key Design Decisions

### Transactional Outbox Pattern

The Transactional Outbox Pattern is used to improve consistency between database transactions and Kafka event publishing.

Events are first stored in the Outbox table within the database transaction. A scheduled publisher retrieves pending events and publishes them to Kafka.

The publisher tracks retry attempts using `retryCount` to handle temporary publishing failures.

### Idempotent Event Processing

Consumers use a dedicated `ProcessedEvent` table to track successfully processed events.

Database-level conflict handling with `ON CONFLICT DO NOTHING` prevents duplicate event records. This helps ensure that repeated delivery of the same event does not produce duplicate side effects.

### Dead Letter Topic (DLT) and Message Replay

Messages that cannot be processed after the configured retry attempts are forwarded to a Dead Letter Topic.

An administrative endpoint is provided to replay failed messages:

`POST /api/admin/dlt/replay`

Access to this endpoint is restricted to users with the `ADMIN` role through Spring Security.

### Security

- HTTP Basic Authentication.
- ADMIN and USER roles.
- BCrypt password hashing.
- Role-based access control for administrative DLT operations.

## Error Handling and Validation

- Request validation using Jakarta Bean Validation.
- Centralized exception handling with `GlobalExceptionHandler`.
- Structured error responses for API clients.
- Kafka retry and DLT handling for failed message processing.

## API Documentation

API documentation is generated using Springdoc OpenAPI.

After starting the application, access Swagger UI at:

http://localhost:8080/swagger-ui/index.html

OpenAPI specification:

http://localhost:8080/v3/api-docs

## Testing

The project includes automated unit, web-layer, and integration tests.

- **JUnit 5 and Mockito:** Test business logic, service behavior, and exception scenarios.
- **Spring Boot Test:** Test application and web-layer behavior.
- **Testcontainers:** Test database-related behavior using containerized PostgreSQL.
- **JaCoCo:** Measure test code coverage.
- **Security Tests:** Verify role-based access and authentication behavior.

Run the automated test suite:

```bash
./mvnw clean verify
```

## Continuous Integration

GitHub Actions runs the automated build and verification pipeline on pushes and pull requests targeting the `main` branch.

The CI workflow uses PostgreSQL, Redis, and Kafka services to validate the application in an automated environment.

## Project Configuration

The application uses environment-based configuration to manage database connections and application credentials.

Sensitive configuration files and local environment files are excluded from version control to prevent accidental exposure of credentials.

The project infrastructure consists of:

- PostgreSQL for persistent data storage.
- Redis for caching.
- Apache Kafka for asynchronous event communication.

## Project Structure

```text
src/
├── main/
│   ├── java/
│   │   └── com/example/campaignpaymentsystem/
│   │       ├── config/
│   │       ├── constants/
│   │       ├── controller/
│   │       ├── dto/
│   │       │   ├── request/
│   │       │   └── response/
│   │       ├── entity/
│   │       ├── enums/
│   │       ├── event/
│   │       ├── exception/
│   │       ├── kafka/
│   │       │   ├── consumer/
│   │       │   ├── dlt/
│   │       │   ├── producer/
│   │       │   └── service/
│   │       ├── mapper/
│   │       ├── outbox/
│   │       ├── repository/
│   │       └── service/
│   └── resources/
└── test/
    └── java/
        └── com/example/campaignpaymentsystem/
            ├── config/
            ├── controller/
            ├── exception/
            ├── kafka/
            ├── mapper/
            ├── outbox/
            └── service/
```
