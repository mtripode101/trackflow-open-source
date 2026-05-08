package com.trackflow.bff.auth.application;

import com.trackflow.bff.auth.api.AuthTokenResponse;
import com.trackflow.bff.auth.api.AuthUserResponse;
import com.trackflow.bff.auth.api.LoginRequest;
import com.trackflow.bff.auth.api.RegisterRequest;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Keeps frontend-facing auth thin while delegating persistence and credential checks to the backend.
 */
@Service
public class AuthBffService {

    private final RestClient restClient;
    private final JwtEncoder jwtEncoder;
    private final java.time.Duration tokenTtl;

    public AuthBffService(
            RestClient.Builder restClientBuilder,
            JwtEncoder jwtEncoder,
            @Value("${trackflow.backend.base-url}") String backendBaseUrl,
            @Value("${trackflow.auth.token-ttl:PT12H}") java.time.Duration tokenTtl
    ) {
        this.jwtEncoder = jwtEncoder;
        this.tokenTtl = tokenTtl;
        this.restClient = restClientBuilder
                .baseUrl(backendBaseUrl)
                .build();
    }

    public AuthTokenResponse register(RegisterRequest request) {
        try {
            ResponseEntity<BackendUserIdentityResponse> response = restClient.post()
                    .uri("/api/v1/internal/auth/register")
                    .body(new BackendRegisterUserRequest(
                            request.email(),
                            request.password(),
                            request.displayName()
                    ))
                    .retrieve()
                    .toEntity(BackendUserIdentityResponse.class);

            return toAuthTokenResponse(requireBody(response));
        } catch (HttpClientErrorException.Conflict exception) {
            throw new AuthConflictException("A user with that email already exists.");
        }
    }

    public AuthTokenResponse login(LoginRequest request) {
        try {
            ResponseEntity<BackendUserIdentityResponse> response = restClient.post()
                    .uri("/api/v1/internal/auth/login")
                    .body(new BackendLoginRequest(request.email(), request.password()))
                    .retrieve()
                    .toEntity(BackendUserIdentityResponse.class);

            return toAuthTokenResponse(requireBody(response));
        } catch (HttpClientErrorException.Unauthorized exception) {
            throw new AuthenticationFailedException("Invalid email or password.");
        }
    }

    public AuthUserResponse me(Jwt jwt) {
        return new AuthUserResponse(
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("displayName")
        );
    }

    private AuthTokenResponse toAuthTokenResponse(BackendUserIdentityResponse backendUser) {
        return new AuthTokenResponse(
                generateToken(backendUser),
                "Bearer",
                new AuthUserResponse(
                        backendUser.userId(),
                        backendUser.email(),
                        backendUser.displayName()
                )
        );
    }

    private String generateToken(BackendUserIdentityResponse backendUser) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(backendUser.userId())
                .issuedAt(now)
                .expiresAt(now.plus(tokenTtl))
                .claim("email", backendUser.email())
                .claim("displayName", backendUser.displayName())
                .build();

        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                claims
        )).getTokenValue();
    }

    private BackendUserIdentityResponse requireBody(ResponseEntity<BackendUserIdentityResponse> response) {
        BackendUserIdentityResponse body = response.getBody();
        if (body == null) {
            throw new IllegalStateException("Backend returned an empty auth response.");
        }
        return body;
    }
}
