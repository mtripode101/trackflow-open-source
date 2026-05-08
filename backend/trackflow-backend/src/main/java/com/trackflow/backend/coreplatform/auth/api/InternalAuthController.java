package com.trackflow.backend.coreplatform.auth.api;

import com.trackflow.backend.coreplatform.auth.application.UserAuthService;
import com.trackflow.backend.coreplatform.auth.application.UserRuntimeContextService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the minimal internal auth surface that the BFF needs in Wave A.
 * Persistent user data stays in the backend so auth is not just a BFF concern.
 */
@RestController
@RequestMapping("/api/v1/internal/auth")
@Tag(name = "Internal Auth")
public class InternalAuthController {

    private final UserAuthService userAuthService;
    private final UserRuntimeContextService userRuntimeContextService;

    public InternalAuthController(
            UserAuthService userAuthService,
            UserRuntimeContextService userRuntimeContextService
    ) {
        this.userAuthService = userAuthService;
        this.userRuntimeContextService = userRuntimeContextService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register one personal user and ensure their runtime context exists")
    public BackendUserIdentityResponse register(@Valid @RequestBody BackendRegisterUserRequest request) {
        return userAuthService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Validate one personal user login against stored password hashes")
    public BackendUserIdentityResponse login(@Valid @RequestBody BackendLoginRequest request) {
        return userAuthService.login(request);
    }

    @GetMapping("/users/{userId}/runtime-context")
    @Operation(summary = "Resolve or create one user's runtime context for the requested template")
    public BackendUserRuntimeContextResponse getRuntimeContext(
            @PathVariable String userId,
            @RequestParam(defaultValue = "job-search") String templateId
    ) {
        return userRuntimeContextService.getOrCreateRuntimeContext(userId, templateId);
    }
}
