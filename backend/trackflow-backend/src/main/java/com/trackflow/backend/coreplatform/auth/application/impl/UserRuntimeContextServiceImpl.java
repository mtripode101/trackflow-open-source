package com.trackflow.backend.coreplatform.auth.application.impl;

import com.trackflow.backend.coreplatform.auth.api.BackendUserRuntimeContextResponse;
import com.trackflow.backend.coreplatform.auth.application.UnknownUserException;
import com.trackflow.backend.coreplatform.auth.application.UserRuntimeContextService;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserRepository;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserRuntimeContextEntity;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserRuntimeContextRepository;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates one persistent runtime scope per user and template so the BFF can stop using one shared MVP context.
 */
@Service
public class UserRuntimeContextServiceImpl implements UserRuntimeContextService {

    private static final String JOB_SEARCH_TEMPLATE_ID = "job-search";

    private final UserRepository userRepository;
    private final UserRuntimeContextRepository userRuntimeContextRepository;

    public UserRuntimeContextServiceImpl(
            UserRepository userRepository,
            UserRuntimeContextRepository userRuntimeContextRepository
    ) {
        this.userRepository = userRepository;
        this.userRuntimeContextRepository = userRuntimeContextRepository;
    }

    @Override
    @Transactional
    public BackendUserRuntimeContextResponse getOrCreateRuntimeContext(String userId, String templateId) {
        if (!JOB_SEARCH_TEMPLATE_ID.equals(templateId)) {
            throw new IllegalArgumentException("Unsupported template id. Wave A supports only job-search.");
        }

        userRepository.findById(userId)
                .orElseThrow(() -> new UnknownUserException("User not found."));

        UserRuntimeContextEntity context = userRuntimeContextRepository
                .findByUserIdAndTemplateId(userId, templateId)
                .orElseGet(() -> createContext(userId, templateId));

        return new BackendUserRuntimeContextResponse(
                context.getUserId(),
                context.getWorkspaceId(),
                context.getModuleInstanceId(),
                context.getTemplateId(),
                context.getCreatedAt()
        );
    }

    private UserRuntimeContextEntity createContext(String userId, String templateId) {
        UserRuntimeContextEntity context = new UserRuntimeContextEntity(
                UUID.randomUUID().toString(),
                userId,
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString(),
                templateId,
                OffsetDateTime.now()
        );
        return userRuntimeContextRepository.save(context);
    }
}
