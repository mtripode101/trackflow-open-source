package com.trackflow.backend.event.log.domain;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Represents the internal event payload used by the backend before persistence.
 *
 * @param eventId the event identifier
 * @param eventType the event type
 * @param eventVersion the contract version
 * @param occurredAt the event time
 * @param sourceService the source service
 * @param workspaceId the workspace identifier
 * @param moduleInstanceId the module instance identifier
 * @param recordId the record identifier
 * @param recordType the record type
 * @param correlationId the correlation identifier
 * @param causationId the causation identifier
 * @param templateId the template identifier
 * @param actorId the actor identifier
 * @param payload the business payload
 */
public record DomainEventPayload(
        String eventId,
        String eventType,
        int eventVersion,
        OffsetDateTime occurredAt,
        String sourceService,
        String workspaceId,
        String moduleInstanceId,
        String recordId,
        String recordType,
        String correlationId,
        String causationId,
        String templateId,
        String actorId,
        Map<String, Object> payload
) {
}

