package com.trackflow.backend.coreplatform.auth.application.impl;

import com.trackflow.backend.coreplatform.auth.api.BackendUserRuntimeContextResponse;
import com.trackflow.backend.coreplatform.auth.application.UnknownUserException;
import com.trackflow.backend.coreplatform.auth.application.UserRuntimeContextService;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserRepository;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserRuntimeContextEntity;
import com.trackflow.backend.coreplatform.auth.infrastructure.persistence.UserRuntimeContextRepository;
import com.trackflow.backend.module.runtime.application.TemplateLifecycleStatus;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionEntity;
import com.trackflow.backend.module.runtime.infrastructure.persistence.TemplateDefinitionRepository;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Creates one persistent runtime scope per user and template so the BFF can stop using one shared MVP context.
 */
@Service
public class UserRuntimeContextServiceImpl implements UserRuntimeContextService {

    private final UserRepository userRepository;
    private final UserRuntimeContextRepository userRuntimeContextRepository;
    private final TemplateDefinitionRepository templateDefinitionRepository;

    public UserRuntimeContextServiceImpl(
            UserRepository userRepository,
            UserRuntimeContextRepository userRuntimeContextRepository,
            TemplateDefinitionRepository templateDefinitionRepository
    ) {
        this.userRepository = userRepository;
        this.userRuntimeContextRepository = userRuntimeContextRepository;
        this.templateDefinitionRepository = templateDefinitionRepository;
    }

    @Override
    @Transactional
    public BackendUserRuntimeContextResponse getOrCreateRuntimeContext(String userId, String templateId) {
        TemplateDefinitionEntity templateDefinition = loadActiveTemplate(templateId);

        userRepository.findById(userId)
                .orElseThrow(() -> new UnknownUserException("User not found."));

        UserRuntimeContextEntity context = userRuntimeContextRepository
                .findByUserIdAndTemplateId(userId, templateDefinition.getTemplateId())
                .orElseGet(() -> createContext(userId, templateDefinition.getTemplateId()));

        return new BackendUserRuntimeContextResponse(
                context.getUserId(),
                context.getWorkspaceId(),
                context.getModuleInstanceId(),
                context.getTemplateId(),
                context.getCreatedAt()
        );
    }

    private TemplateDefinitionEntity loadActiveTemplate(String templateId) {
        if (templateId == null || templateId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "templateId is required.");
        }

        TemplateDefinitionEntity templateDefinition = templateDefinitionRepository
                .findFirstByTemplateIdOrderByTemplateVersionDesc(templateId.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found: " + templateId));

        TemplateLifecycleStatus lifecycleStatus =
                TemplateLifecycleStatus.fromPersistenceValue(templateDefinition.getLifecycleStatus());

        if (lifecycleStatus != TemplateLifecycleStatus.ACTIVE || !templateDefinition.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only active templates can resolve runtime context."
            );
        }

        return templateDefinition;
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
