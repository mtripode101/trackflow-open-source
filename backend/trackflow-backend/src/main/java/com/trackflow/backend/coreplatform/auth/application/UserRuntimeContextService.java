package com.trackflow.backend.coreplatform.auth.application;

import com.trackflow.backend.coreplatform.auth.api.BackendUserRuntimeContextResponse;

/**
 * Resolves the persisted runtime scope that one authenticated user should operate inside.
 */
public interface UserRuntimeContextService {

    BackendUserRuntimeContextResponse getOrCreateRuntimeContext(String userId, String templateId);
}
