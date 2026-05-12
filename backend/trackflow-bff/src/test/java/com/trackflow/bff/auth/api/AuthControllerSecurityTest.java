package com.trackflow.bff.auth.api;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.bff.auth.application.AuthBffService;
import com.trackflow.bff.config.ApiExceptionHandler;
import com.trackflow.bff.config.SecurityConfig;
import com.trackflow.bff.jobsearch.api.JobSearchController;
import com.trackflow.bff.jobsearch.application.JobSearchBffService;
import com.trackflow.bff.template.api.TemplateCatalogController;
import com.trackflow.bff.template.application.TemplateCatalogBffService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({AuthController.class, JobSearchController.class, TemplateCatalogController.class, ApiExceptionHandler.class})
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
        "trackflow.auth.jwt-secret=trackflow-wave-a-local-jwt-secret-1234567890"
})
class AuthControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthBffService authBffService;

    @MockBean
    private JobSearchBffService jobSearchBffService;

    @MockBean
    private TemplateCatalogBffService templateCatalogBffService;

    @Test
    void meWithValidTokenReturnsAuthenticatedIdentity() throws Exception {
        given(authBffService.me(org.mockito.ArgumentMatchers.any()))
                .willReturn(new AuthUserResponse("user-001", "alice@example.com", "Alice"));

        mockMvc.perform(get("/api/v1/auth/me")
                        .with(jwt().jwt(jwt -> jwt
                                .subject("user-001")
                                .claim("email", "alice@example.com")
                                .claim("displayName", "Alice"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("user-001"))
                .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    void protectedJobSearchEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/job-search/applications"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(jobSearchBffService);
    }

    @Test
    void protectedTemplatesEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/templates"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(templateCatalogBffService);
    }

    @Test
    void protectedTemplateDetailEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/templates/job-search"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(templateCatalogBffService);
    }

    @Test
    void registerEndpointRemainsPublic() throws Exception {
        given(authBffService.register(org.mockito.ArgumentMatchers.any()))
                .willReturn(new AuthTokenResponse(
                        "token-123",
                        "Bearer",
                        new AuthUserResponse("user-001", "alice@example.com", "Alice")
                ));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alice@example.com",
                                  "password": "secret-123",
                                  "displayName": "Alice"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("token-123"))
                .andExpect(jsonPath("$.user.userId").value("user-001"));
    }
}
