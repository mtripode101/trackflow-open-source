package com.trackflow.backend.event.log.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.trackflow.backend.event.log.domain.DomainEventPayload;
import java.time.OffsetDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PostgresEventPublisherTest {

    @Mock
    private DomainEventRepository domainEventRepository;

    @Captor
    private ArgumentCaptor<DomainEventEntity> entityCaptor;

    @Test
    void publishMapsPayloadIntoDomainEventEntity() {
        PostgresEventPublisher publisher = new PostgresEventPublisher(domainEventRepository);
        DomainEventPayload payload = new DomainEventPayload(
                "evt-001",
                "application.created",
                1,
                OffsetDateTime.parse("2026-04-27T13:00:19Z"),
                "trackflow-backend",
                "ws-001",
                "mod-001",
                "rec-001",
                "application",
                "corr-001",
                "cmd-rec-001",
                "tpl-job-search-v1",
                "user-001",
                Map.of("company", "Acme", "role", "Backend Engineer")
        );

        publisher.publish(payload);

        verify(domainEventRepository).save(entityCaptor.capture());
        DomainEventEntity savedEntity = entityCaptor.getValue();
        assertThat(ReflectionTestUtils.getField(savedEntity, "eventId")).isEqualTo("evt-001");
        assertThat(ReflectionTestUtils.getField(savedEntity, "eventType")).isEqualTo("application.created");
        assertThat(ReflectionTestUtils.getField(savedEntity, "recordType")).isEqualTo("application");
        assertThat(ReflectionTestUtils.getField(savedEntity, "sourceService")).isEqualTo("trackflow-backend");
        assertThat(ReflectionTestUtils.getField(savedEntity, "payload"))
                .isEqualTo(Map.of("company", "Acme", "role", "Backend Engineer"));
    }
}
