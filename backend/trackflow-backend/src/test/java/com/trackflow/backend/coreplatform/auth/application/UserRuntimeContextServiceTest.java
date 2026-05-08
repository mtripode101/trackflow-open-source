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
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserRuntimeContextServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserRuntimeContextRepository userRuntimeContextRepository;

    @Captor
    private ArgumentCaptor<UserRuntimeContextEntity> contextCaptor;

    private UserRuntimeContextService userRuntimeContextService;

    @BeforeEach
    void setUp() {
        userRuntimeContextService = new UserRuntimeContextServiceImpl(userRepository, userRuntimeContextRepository);
    }

    @Test
    void getOrCreateRuntimeContextCreatesOneWhenMissing() {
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
        assertThat(response.moduleInstanceId()).isNotBlank();
    }

    @Test
    void getOrCreateRuntimeContextReturnsExistingUserSpecificContext() {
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
        when(userRepository.findById("missing-user")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userRuntimeContextService.getOrCreateRuntimeContext("missing-user", "job-search"))
                .isInstanceOf(UnknownUserException.class)
                .hasMessage("User not found.");
    }

    @Test
    void getOrCreateRuntimeContextRejectsUnsupportedTemplates() {
        assertThatThrownBy(() -> userRuntimeContextService.getOrCreateRuntimeContext("user-001", "custom-template"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unsupported template id. Wave A supports only job-search.");
        verifyNoInteractions(userRepository, userRuntimeContextRepository);
    }
}
