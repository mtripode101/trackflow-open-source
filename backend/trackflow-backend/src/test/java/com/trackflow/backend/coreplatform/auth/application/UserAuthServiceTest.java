package com.trackflow.backend.coreplatform.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.trackflow.backend.coreplatform.auth.api.BackendLoginRequest;
import com.trackflow.backend.coreplatform.auth.api.BackendRegisterUserRequest;
import com.trackflow.backend.coreplatform.auth.api.BackendUserRuntimeContextResponse;
import com.trackflow.backend.coreplatform.auth.application.impl.UserAuthServiceImpl;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserEntity;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserRepository;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class UserAuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserRuntimeContextService userRuntimeContextService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Captor
    private ArgumentCaptor<UserEntity> userCaptor;

    private UserAuthService userAuthService;

    @BeforeEach
    void setUp() {
        userAuthService = new UserAuthServiceImpl(userRepository, userRuntimeContextService, passwordEncoder);
    }

    @Test
    void registerNormalizesEmailHashesPasswordAndEnsuresRuntimeContext() {
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret-123")).thenReturn("hashed-secret");
        when(userRuntimeContextService.getOrCreateRuntimeContext(any(), eq("job-search")))
                .thenReturn(new BackendUserRuntimeContextResponse(
                        "user-001",
                        "ws-001",
                        "mod-001",
                        "job-search",
                        OffsetDateTime.parse("2026-05-08T12:00:00Z")
                ));

        var response = userAuthService.register(new BackendRegisterUserRequest(
                "  Alice@Example.com ",
                "secret-123",
                "Alice"
        ));

        verify(userRepository).save(userCaptor.capture());
        UserEntity saved = userCaptor.getValue();
        assertThat(ReflectionTestUtils.getField(saved, "email")).isEqualTo("alice@example.com");
        assertThat(ReflectionTestUtils.getField(saved, "passwordHash")).isEqualTo("hashed-secret");
        verify(userRuntimeContextService).getOrCreateRuntimeContext(saved.getId(), "job-search");
        assertThat(response.email()).isEqualTo("alice@example.com");
        assertThat(response.displayName()).isEqualTo("Alice");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.findByEmail("alice@example.com"))
                .thenReturn(Optional.of(new UserEntity(
                        "user-001",
                        "alice@example.com",
                        "hash",
                        "Alice",
                        OffsetDateTime.now(),
                        OffsetDateTime.now()
                )));

        assertThatThrownBy(() -> userAuthService.register(new BackendRegisterUserRequest(
                "alice@example.com",
                "secret-123",
                "Alice"
        )))
                .isInstanceOf(EmailAlreadyRegisteredException.class)
                .hasMessage("A user with that email already exists.");
    }

    @Test
    void loginReturnsIdentityAndEnsuresRuntimeContext() {
        UserEntity user = new UserEntity(
                "user-001",
                "alice@example.com",
                "hashed-secret",
                "Alice",
                OffsetDateTime.parse("2026-05-08T12:00:00Z"),
                OffsetDateTime.parse("2026-05-08T12:00:00Z")
        );
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret-123", "hashed-secret")).thenReturn(true);

        var response = userAuthService.login(new BackendLoginRequest("alice@example.com", "secret-123"));

        verify(userRuntimeContextService).getOrCreateRuntimeContext("user-001", "job-search");
        assertThat(response.userId()).isEqualTo("user-001");
        assertThat(response.email()).isEqualTo("alice@example.com");
    }

    @Test
    void loginRejectsBadCredentials() {
        UserEntity user = new UserEntity(
                "user-001",
                "alice@example.com",
                "hashed-secret",
                "Alice",
                OffsetDateTime.now(),
                OffsetDateTime.now()
        );
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-secret", "hashed-secret")).thenReturn(false);

        assertThatThrownBy(() -> userAuthService.login(new BackendLoginRequest("alice@example.com", "wrong-secret")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password.");
    }
}
