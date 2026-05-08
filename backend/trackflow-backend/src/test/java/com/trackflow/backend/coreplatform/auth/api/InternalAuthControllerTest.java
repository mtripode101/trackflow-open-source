package com.trackflow.backend.coreplatform.auth.api;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.backend.coreplatform.auth.application.UserAuthService;
import com.trackflow.backend.coreplatform.auth.application.UserRuntimeContextService;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(InternalAuthController.class)
class InternalAuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserAuthService userAuthService;

    @MockBean
    private UserRuntimeContextService userRuntimeContextService;

    @Test
    void registerReturnsCreatedUserIdentity() throws Exception {
        given(userAuthService.register(org.mockito.ArgumentMatchers.any()))
                .willReturn(new BackendUserIdentityResponse(
                        "user-001",
                        "alice@example.com",
                        "Alice",
                        OffsetDateTime.parse("2026-05-08T12:00:00Z")
                ));

        mockMvc.perform(post("/api/v1/internal/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alice@example.com",
                                  "password": "secret-123",
                                  "displayName": "Alice"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value("user-001"))
                .andExpect(jsonPath("$.email").value("alice@example.com"));

        verify(userAuthService).register(org.mockito.ArgumentMatchers.any(BackendRegisterUserRequest.class));
    }

    @Test
    void loginReturnsUserIdentity() throws Exception {
        given(userAuthService.login(org.mockito.ArgumentMatchers.any()))
                .willReturn(new BackendUserIdentityResponse(
                        "user-001",
                        "alice@example.com",
                        "Alice",
                        OffsetDateTime.parse("2026-05-08T12:00:00Z")
                ));

        mockMvc.perform(post("/api/v1/internal/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alice@example.com",
                                  "password": "secret-123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("user-001"));
    }

    @Test
    void getRuntimeContextReturnsResolvedScope() throws Exception {
        given(userRuntimeContextService.getOrCreateRuntimeContext("user-001", "job-search"))
                .willReturn(new BackendUserRuntimeContextResponse(
                        "user-001",
                        "ws-001",
                        "mod-001",
                        "job-search",
                        OffsetDateTime.parse("2026-05-08T12:00:00Z")
                ));

        mockMvc.perform(get("/api/v1/internal/auth/users/user-001/runtime-context")
                        .param("templateId", "job-search"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workspaceId").value("ws-001"))
                .andExpect(jsonPath("$.moduleInstanceId").value("mod-001"))
                .andExpect(jsonPath("$.templateId").value("job-search"));
    }
}
