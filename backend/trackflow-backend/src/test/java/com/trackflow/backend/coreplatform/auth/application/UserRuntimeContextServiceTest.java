package com.trackflow.backend.coreplatform.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.trackflow.backend.coreplatform.auth.application.impl.UserRuntimeContextServiceImpl;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserEntity;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserRepository;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserRuntimeContextEntity;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserRuntimeContextRepository;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserRuntimeContextServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserRuntimeContextRepository userRuntimeContextRepository;

    @Mock
    private TemplateDefinitionRepository templateDefinitionRepository;

    @Captor
    private ArgumentCaptor<UserRuntimeContextEntity> contextCaptor;

    private UserRuntimeContextService userRuntimeContextService;

    @BeforeEach
    void setUp() {
        userRuntimeContextService = new UserRuntimeContextServiceImpl(
                userRepository,
                userRuntimeContextRepository,
                templateDefinitionRepository
        );
    }

    @Test
    void getOrCreateRuntimeContextCreatesOneWhenMissing() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("job-search"))
                .thenReturn(Optional.of(activeTemplate("job-search")));
        when(userRepository.findById("user-001")).thenReturn(Optional.of(new UserEntity(
                "user-001",
                "alice@example.com",
                "hash",
                "Alice",
                OffsetDateTime.now(),
                OffsetDateTime.now()
        )));
        when(userRuntimeContextRepository.findByUserIdAndTemplateId("user-001", "job-search"))
                .thenReturn(Optional.empty());
        when(userRuntimeContextRepository.save(any(UserRuntimeContextEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = userRuntimeContextService.getOrCreateRuntimeContext("user-001", "job-search");

        verify(userRuntimeContextRepository).save(contextCaptor.capture());
        UserRuntimeContextEntity saved = contextCaptor.getValue();
        assertThat(ReflectionTestUtils.getField(saved, "userId")).isEqualTo("user-001");
        assertThat(ReflectionTestUtils.getField(saved, "templateId")).isEqualTo("job-search");
        assertThat(response.userId()).isEqualTo("user-001");
        assertThat(response.workspaceId()).isNotBlank();
        assertThat(response.workspaceId()).isNotEqualTo("workspace-default");
        assertThat(response.moduleInstanceId()).isNotBlank();
        assertThat(response.moduleInstanceId()).isNotEqualTo("template-job-search");
    }

    @Test
    void getOrCreateRuntimeContextReturnsExistingUserSpecificContext() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("job-search"))
                .thenReturn(Optional.of(activeTemplate("job-search")));
        when(userRepository.findById("user-002")).thenReturn(Optional.of(new UserEntity(
                "user-002",
                "bob@example.com",
                "hash",
                "Bob",
                OffsetDateTime.now(),
                OffsetDateTime.now()
        )));
        when(userRuntimeContextRepository.findByUserIdAndTemplateId("user-002", "job-search"))
                .thenReturn(Optional.of(new UserRuntimeContextEntity(
                        "ctx-002",
                        "user-002",
                        "ws-002",
                        "mod-002",
                        "job-search",
                        OffsetDateTime.parse("2026-05-08T12:00:00Z")
                )));

        var response = userRuntimeContextService.getOrCreateRuntimeContext("user-002", "job-search");

        verify(userRuntimeContextRepository).findByUserIdAndTemplateId("user-002", "job-search");
        assertThat(response.userId()).isEqualTo("user-002");
        assertThat(response.workspaceId()).isEqualTo("ws-002");
        assertThat(response.moduleInstanceId()).isEqualTo("mod-002");
    }

    @Test
    void getOrCreateRuntimeContextRejectsUnknownUsers() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("job-search"))
                .thenReturn(Optional.of(activeTemplate("job-search")));
        when(userRepository.findById("missing-user")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userRuntimeContextService.getOrCreateRuntimeContext("missing-user", "job-search"))
                .isInstanceOf(UnknownUserException.class)
                .hasMessage("User not found.");
    }

    @Test
    void getOrCreateRuntimeContextCreatesOneForActiveGenericTemplate() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("travel-planner"))
                .thenReturn(Optional.of(activeTemplate("travel-planner")));
        when(userRepository.findById("user-003")).thenReturn(Optional.of(new UserEntity(
                "user-003",
                "casey@example.com",
                "hash",
                "Casey",
                OffsetDateTime.now(),
                OffsetDateTime.now()
        )));
        when(userRuntimeContextRepository.findByUserIdAndTemplateId("user-003", "travel-planner"))
                .thenReturn(Optional.empty());
        when(userRuntimeContextRepository.save(any(UserRuntimeContextEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = userRuntimeContextService.getOrCreateRuntimeContext("user-003", "travel-planner");

        verify(userRuntimeContextRepository).save(contextCaptor.capture());
        UserRuntimeContextEntity saved = contextCaptor.getValue();
        assertThat(ReflectionTestUtils.getField(saved, "templateId")).isEqualTo("travel-planner");
        assertThat(response.userId()).isEqualTo("user-003");
        assertThat(response.workspaceId()).isNotBlank().isNotEqualTo("workspace-default");
        assertThat(response.moduleInstanceId()).isNotBlank().isNotEqualTo("template-travel-planner");
    }

    @Test
    void getOrCreateRuntimeContextRejectsUnknownTemplates() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("custom-template"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> userRuntimeContextService.getOrCreateRuntimeContext("user-001", "custom-template"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Template not found: custom-template");
        verifyNoInteractions(userRepository, userRuntimeContextRepository);
    }

    @Test
    void getOrCreateRuntimeContextRejectsInactiveTemplates() {
        when(templateDefinitionRepository.findFirstByTemplateIdOrderByTemplateVersionDesc("draft-template"))
                .thenReturn(Optional.of(inactiveTemplate("draft-template")));

        assertThatThrownBy(() -> userRuntimeContextService.getOrCreateRuntimeContext("user-001", "draft-template"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Only active templates can resolve runtime context.");
        verifyNoInteractions(userRepository, userRuntimeContextRepository);
    }

    private TemplateDefinitionEntity activeTemplate(String templateId) {
        return new TemplateDefinitionEntity(
                "tpl-" + templateId + "-v1",
                templateId,
                1,
                "Template",
                "Template description.",
                "record",
                "created",
                true,
                true,
                "active",
                LocalDateTime.parse("2026-05-10T10:00:00"),
                LocalDateTime.parse("2026-05-10T10:00:00")
        );
    }

    private TemplateDefinitionEntity inactiveTemplate(String templateId) {
        return new TemplateDefinitionEntity(
                "tpl-" + templateId + "-v1",
                templateId,
                1,
                "Template",
                "Template description.",
                "record",
                "created",
                true,
                false,
                "draft",
                LocalDateTime.parse("2026-05-10T10:00:00"),
                LocalDateTime.parse("2026-05-10T10:00:00")
        );
    }
}
