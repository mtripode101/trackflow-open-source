package com.trackflow.bff.jobsearch.application;

import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Resolves the authenticated user's persisted runtime scope from the backend instead of using one shared MVP context.
 */
@Service
public class AuthenticatedRuntimeContextResolver {

    private final RestClient restClient;
    private final JobSearchTemplateContext jobSearchTemplateContext;

    public AuthenticatedRuntimeContextResolver(
            RestClient.Builder restClientBuilder,
            JobSearchTemplateContext jobSearchTemplateContext,
            @Value("${trackflow.backend.base-url}") String backendBaseUrl
    ) {
        this.jobSearchTemplateContext = jobSearchTemplateContext;
        this.restClient = restClientBuilder.baseUrl(backendBaseUrl).build();
    }

    public AuthenticatedRuntimeContext resolve() {
        return resolve(jobSearchTemplateContext.templateId());
    }

    public AuthenticatedRuntimeContext resolve(String templateId) {
        Jwt jwt = currentJwt();
        BackendUserRuntimeContextResponse response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/internal/auth/users/{userId}/runtime-context")
                        .queryParam("templateId", templateId)
                        .build(jwt.getSubject()))
                .retrieve()
                .body(BackendUserRuntimeContextResponse.class);

        if (response == null) {
            throw new IllegalStateException("Backend returned an empty runtime context response.");
        }

        return new AuthenticatedRuntimeContext(
                jwt.getSubject(),
                response.workspaceId(),
                response.moduleInstanceId(),
                response.templateId()
        );
    }

    private Jwt currentJwt() {
        Object authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthenticationToken)) {
            throw new IllegalStateException("Authenticated runtime context requires a JWT-backed principal.");
        }
        return Objects.requireNonNull(jwtAuthenticationToken.getToken(), "JWT token must be available.");
    }
}
