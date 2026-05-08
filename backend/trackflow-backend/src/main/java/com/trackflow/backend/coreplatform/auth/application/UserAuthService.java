package com.trackflow.backend.coreplatform.auth.application;

import com.trackflow.backend.coreplatform.auth.api.BackendLoginRequest;
import com.trackflow.backend.coreplatform.auth.api.BackendRegisterUserRequest;
import com.trackflow.backend.coreplatform.auth.api.BackendUserIdentityResponse;

/**
 * Handles the backend-owned user lifecycle for the first personal auth foundation.
 */
public interface UserAuthService {

    BackendUserIdentityResponse register(BackendRegisterUserRequest request);

    BackendUserIdentityResponse login(BackendLoginRequest request);
}
