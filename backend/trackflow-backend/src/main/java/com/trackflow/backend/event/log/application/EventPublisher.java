package com.trackflow.backend.event.log.application;

import com.trackflow.backend.event.log.domain.DomainEventPayload;

/**
 * Publishes domain events into the MVP event log storage.
 */
public interface EventPublisher {

    /**
     * Persists a domain event.
     *
     * @param eventPayload the event payload to store
     */
    void publish(DomainEventPayload eventPayload);
}

