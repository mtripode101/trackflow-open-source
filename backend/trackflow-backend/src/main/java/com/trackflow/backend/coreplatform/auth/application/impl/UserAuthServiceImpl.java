package com.trackflow.backend.coreplatform.auth.application.impl;

import com.trackflow.backend.coreplatform.auth.api.BackendLoginRequest;
import com.trackflow.backend.coreplatform.auth.api.BackendRegisterUserRequest;
import com.trackflow.backend.coreplatform.auth.api.BackendUserIdentityResponse;
import com.trackflow.backend.coreplatform.auth.application.EmailAlreadyRegisteredException;
import com.trackflow.backend.coreplatform.auth.application.InvalidCredentialsException;
import com.trackflow.backend.coreplatform.auth.application.UserAuthService;
import com.trackflow.backend.coreplatform.auth.application.UserRuntimeContextService;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserEntity;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserRepository;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Persists personal users in the backend and validates passwords against stored hashes.
 */
@Service
public class UserAuthServiceImpl implements UserAuthService {

    private static final String JOB_SEARCH_TEMPLATE_ID = "job-search";

    private final UserRepository userRepository;
    private final UserRuntimeContextService userRuntimeContextService;
    private final PasswordEncoder passwordEncoder;

    public UserAuthServiceImpl(
            UserRepository userRepository,
            UserRuntimeContextService userRuntimeContextService,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.userRuntimeContextService = userRuntimeContextService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public BackendUserIdentityResponse register(BackendRegisterUserRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new EmailAlreadyRegisteredException("A user with that email already exists.");
        }

        OffsetDateTime now = OffsetDateTime.now();
        UserEntity user = new UserEntity(
                UUID.randomUUID().toString(),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.displayName().trim(),
                now,
                now
        );
        userRepository.save(user);

        // Registration should leave the user ready to use the seeded Job Search runtime immediately.
        userRuntimeContextService.getOrCreateRuntimeContext(user.getId(), JOB_SEARCH_TEMPLATE_ID);
        return toIdentity(user);
    }

    @Override
    public BackendUserIdentityResponse login(BackendLoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        UserEntity user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid email or password.");
        }

        // Login also heals missing runtime context records for older users created before this wave.
        userRuntimeContextService.getOrCreateRuntimeContext(user.getId(), JOB_SEARCH_TEMPLATE_ID);
        return toIdentity(user);
    }

    private BackendUserIdentityResponse toIdentity(UserEntity user) {
        return new BackendUserIdentityResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getCreatedAt()
        );
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
