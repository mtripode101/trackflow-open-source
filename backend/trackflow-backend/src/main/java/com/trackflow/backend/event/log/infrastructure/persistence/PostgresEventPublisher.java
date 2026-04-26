package com.trackflow.backend.event.log.infrastructure.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import org.springframework.stereotype.Component;

/**
 * Persists domain events in PostgreSQL for the MVP event log.
 */
@Component
public class PostgresEventPublisher implements EventPublisher {

    private final DomainEventRepository domainEventRepository;
    private final ObjectMapper objectMapper;

    public PostgresEventPublisher(DomainEventRepository domainEventRepository, ObjectMapper objectMapper) {
        this.domainEventRepository = domainEventRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(DomainEventPayload eventPayload) {
        try {
            domainEventRepository.save(new DomainEventEntity(
                    eventPayload.eventId(),
                    eventPayload.eventType(),
                    eventPayload.eventVersion(),
                    eventPayload.occurredAt(),
                    eventPayload.sourceService(),
                    eventPayload.workspaceId(),
                    eventPayload.moduleInstanceId(),
                    eventPayload.recordId(),
                    eventPayload.recordType(),
                    eventPayload.correlationId(),
                    eventPayload.causationId(),
                    eventPayload.templateId(),
                    eventPayload.actorId(),
                    objectMapper.writeValueAsString(eventPayload.payload())
            ));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize domain event payload.", exception);
        }
    }
}

