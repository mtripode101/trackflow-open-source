package com.trackflow.bff.auth.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.trackflow.bff.auth.api.LoginRequest;
import com.trackflow.bff.auth.api.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import javax.crypto.spec.SecretKeySpec;

class AuthBffServiceTest {

    private static final String SECRET = "trackflow-wave-a-local-jwt-secret-1234567890";

    private MockRestServiceServer server;
    private AuthBffService authBffService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        JwtEncoder jwtEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(
                new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256")
        ));
        authBffService = new AuthBffService(builder, jwtEncoder, "http://localhost:8096", java.time.Duration.ofHours(12));
    }

    @Test
    void registerSuccessReturnsTokenAndUserIdentity() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/auth/register"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andRespond(withSuccess("""
                        {
                          "userId": "user-001",
                          "email": "alice@example.com",
                          "displayName": "Alice",
                          "createdAt": "2026-05-08T12:00:00Z"
                        }
                        """, MediaType.APPLICATION_JSON));

        var response = authBffService.register(new RegisterRequest("alice@example.com", "secret-123", "Alice"));

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().userId()).isEqualTo("user-001");
        assertThat(response.user().email()).isEqualTo("alice@example.com");
        server.verify();
    }

    @Test
    void loginSuccessReturnsTokenAndUserIdentity() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/auth/login"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {
                          "userId": "user-001",
                          "email": "alice@example.com",
                          "displayName": "Alice",
                          "createdAt": "2026-05-08T12:00:00Z"
                        }
                        """, MediaType.APPLICATION_JSON));

        var response = authBffService.login(new LoginRequest("alice@example.com", "secret-123"));

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.user().displayName()).isEqualTo("Alice");
        server.verify();
    }

    @Test
    void loginFailureWithBadCredentialsReturnsFrontendFacingAuthError() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/auth/login"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> authBffService.login(new LoginRequest("alice@example.com", "wrong-secret")))
                .isInstanceOf(AuthenticationFailedException.class)
                .hasMessage("Invalid email or password.");
        server.verify();
    }
}
