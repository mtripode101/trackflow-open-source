package com.trackflow.backend.event.log.infrastructure.persistence;

import com.trackflow.backend.event.log.application.EventPublisher;
import com.trackflow.backend.event.log.domain.DomainEventPayload;
import org.springframework.stereotype.Component;

/**
 * Persists domain events in PostgreSQL for the MVP event log.
 */
@Component
public class PostgresEventPublisher implements EventPublisher {

    private final DomainEventRepository domainEventRepository;

    public PostgresEventPublisher(DomainEventRepository domainEventRepository) {
        this.domainEventRepository = domainEventRepository;
    }

    @Override
    public void publish(DomainEventPayload eventPayload) {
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
                eventPayload.payload()
        ));
    }
}
