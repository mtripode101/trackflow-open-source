package com.trackflow.backend.event.log.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Stores persisted domain events for the MVP event log.
 */
@Entity
@Table(name = "domain_events", schema = "event_log")
public class DomainEventEntity {

    @Id
    @Column(name = "event_id", nullable = false)
    private String eventId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "event_version", nullable = false)
    private int eventVersion;

    @Column(name = "occurred_at", nullable = false)
    private OffsetDateTime occurredAt;

    @Column(name = "source_service", nullable = false)
    private String sourceService;

    @Column(name = "workspace_id", nullable = false)
    private String workspaceId;

    @Column(name = "module_instance_id", nullable = false)
    private String moduleInstanceId;

    @Column(name = "record_id", nullable = false)
    private String recordId;

    @Column(name = "record_type", nullable = false)
    private String recordType;

    @Column(name = "correlation_id", nullable = false)
    private String correlationId;

    @Column(name = "causation_id", nullable = false)
    private String causationId;

    @Column(name = "template_id")
    private String templateId;

    @Column(name = "actor_id")
    private String actorId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> payload;

    protected DomainEventEntity() {
    }

    public DomainEventEntity(String eventId, String eventType, int eventVersion, OffsetDateTime occurredAt,
                             String sourceService, String workspaceId, String moduleInstanceId, String recordId,
                             String recordType, String correlationId, String causationId, String templateId,
                             String actorId, Map<String, Object> payload) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.eventVersion = eventVersion;
        this.occurredAt = occurredAt;
        this.sourceService = sourceService;
        this.workspaceId = workspaceId;
        this.moduleInstanceId = moduleInstanceId;
        this.recordId = recordId;
        this.recordType = recordType;
        this.correlationId = correlationId;
        this.causationId = causationId;
        this.templateId = templateId;
        this.actorId = actorId;
        this.payload = payload;
    }

    public String getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public int getEventVersion() {
        return eventVersion;
    }

    public OffsetDateTime getOccurredAt() {
        return occurredAt;
    }

    public String getSourceService() {
        return sourceService;
    }

    public String getWorkspaceId() {
        return workspaceId;
    }

    public String getModuleInstanceId() {
        return moduleInstanceId;
    }

    public String getRecordId() {
        return recordId;
    }

    public String getRecordType() {
        return recordType;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public String getCausationId() {
        return causationId;
    }

    public String getTemplateId() {
        return templateId;
    }

    public String getActorId() {
        return actorId;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }
}
