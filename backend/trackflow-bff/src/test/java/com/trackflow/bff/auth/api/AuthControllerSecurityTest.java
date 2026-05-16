package com.trackflow.bff.auth.api;

import static org.mockito.BDDMockito.given;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.bff.auth.application.AuthBffService;
import com.trackflow.bff.config.ApiExceptionHandler;
import com.trackflow.bff.config.SecurityConfig;
import com.trackflow.bff.config.WebConfig;
import com.trackflow.bff.jobsearch.api.JobSearchController;
import com.trackflow.bff.jobsearch.application.JobSearchBffService;
import com.trackflow.bff.runtime.api.RuntimeRecordResponse;
import com.trackflow.bff.runtime.api.RuntimeTemplateController;
import com.trackflow.bff.runtime.application.RuntimeTemplateBffService;
import com.trackflow.bff.template.api.TemplateAdminController;
import com.trackflow.bff.template.api.TemplateDraftResponse;
import com.trackflow.bff.template.application.TemplateAdminBffService;
import com.trackflow.bff.template.api.TemplateCatalogController;
import com.trackflow.bff.template.application.TemplateCatalogBffService;
import java.time.OffsetDateTime;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;

@WebMvcTest({
        AuthController.class,
        JobSearchController.class,
        TemplateCatalogController.class,
        TemplateAdminController.class,
        RuntimeTemplateController.class,
        ApiExceptionHandler.class
})
@Import({SecurityConfig.class, WebConfig.class})
@TestPropertySource(properties = {
        "trackflow.auth.jwt-secret=trackflow-wave-a-local-jwt-secret-1234567890",
        "trackflow.frontend.allowed-origin=http://localhost:5173"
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

    @MockBean
    private TemplateAdminBffService templateAdminBffService;

    @MockBean
    private RuntimeTemplateBffService runtimeTemplateBffService;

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
    void protectedTemplateAdminEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/template-admin/templates/reading-list/draft"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(templateAdminBffService);
    }

    @Test
    void protectedRuntimeEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(post("/api/v1/runtime/templates/travel-planner/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fieldValues": {
                                    "name": "Trip to Japan"
                                  }
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(runtimeTemplateBffService);
    }

    @Test
    void protectedRuntimeListEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/runtime/templates/travel-planner/records"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(runtimeTemplateBffService);
    }

    @Test
    void protectedRuntimeDetailEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/runtime/templates/travel-planner/records/REC-123"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(runtimeTemplateBffService);
    }

    @Test
    void protectedRuntimeStatusEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(post("/api/v1/runtime/templates/travel-planner/records/REC-123/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "booked"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(runtimeTemplateBffService);
    }

    @Test
    void protectedRuntimeTimelineEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/runtime/templates/travel-planner/records/REC-123/timeline"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(runtimeTemplateBffService);
    }

    @Test
    void protectedRuntimeNoteEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(post("/api/v1/runtime/templates/travel-planner/records/REC-123/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "note": "Flight booked for June."
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(runtimeTemplateBffService);
    }

    @Test
    void protectedRuntimeEditEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/v1/runtime/templates/travel-planner/records/REC-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fieldValues": {
                                    "name": "Trip to Mendoza"
                                  }
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(runtimeTemplateBffService);
    }

    @Test
    void templateAdminPreflightRequestIsAllowedForDraftUpdate() throws Exception {
        mockMvc.perform(options("/api/v1/template-admin/templates/travel-planner/draft")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "PUT"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("PUT")));

        verifyNoInteractions(templateAdminBffService);
    }

    @Test
    void protectedTemplateAdminEndpointWithTokenReachesController() throws Exception {
        given(templateAdminBffService.getDraft("travel-planner"))
                .willReturn(new TemplateDraftResponse(
                        "travel-planner",
                        1,
                        "draft",
                        "Travel Planner",
                        "Plan trips.",
                        "trip",
                        "planned",
                        List.of(),
                        List.of()
                ));

        mockMvc.perform(get("/api/v1/template-admin/templates/travel-planner/draft")
                        .with(jwt().jwt(jwt -> jwt.subject("user-001"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templateId").value("travel-planner"));

        verify(templateAdminBffService).getDraft("travel-planner");
    }

    @Test
    void protectedRuntimeEndpointWithTokenReachesController() throws Exception {
        given(runtimeTemplateBffService.createRecord(org.mockito.ArgumentMatchers.eq("travel-planner"), org.mockito.ArgumentMatchers.any()))
                .willReturn(new RuntimeRecordResponse(
                        "REC-123",
                        "travel-planner",
                        1,
                        "travel-plan",
                        "planned",
                        "user-789",
                        "user-789",
                        OffsetDateTime.parse("2026-05-13T10:15:30Z"),
                        Map.of("name", "Trip to Japan")
                ));

        mockMvc.perform(post("/api/v1/runtime/templates/travel-planner/records")
                        .with(jwt().jwt(jwt -> jwt.subject("user-001")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fieldValues": {
                                    "name": "Trip to Japan"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicId").value("REC-123"));

        verify(runtimeTemplateBffService)
                .createRecord(org.mockito.ArgumentMatchers.eq("travel-planner"), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void protectedRuntimeListEndpointWithTokenReachesController() throws Exception {
        given(runtimeTemplateBffService.listRecords("travel-planner"))
                .willReturn(new com.trackflow.bff.runtime.api.RuntimeRecordListResponse(List.of(
                        new RuntimeRecordResponse(
                                "REC-123",
                                "travel-planner",
                                1,
                                "travel-plan",
                                "planned",
                                "user-789",
                                "user-789",
                                OffsetDateTime.parse("2026-05-13T10:15:30Z"),
                                Map.of("name", "Trip to Japan")
                        )
                )));

        mockMvc.perform(get("/api/v1/runtime/templates/travel-planner/records")
                        .with(jwt().jwt(jwt -> jwt.subject("user-001"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.records[0].publicId").value("REC-123"));

        verify(runtimeTemplateBffService).listRecords("travel-planner");
    }

    @Test
    void protectedRuntimeDetailEndpointWithTokenReachesController() throws Exception {
        given(runtimeTemplateBffService.getRecord("travel-planner", "REC-123"))
                .willReturn(new RuntimeRecordResponse(
                        "REC-123",
                        "travel-planner",
                        1,
                        "travel-plan",
                        "planned",
                        "user-789",
                        "user-789",
                        OffsetDateTime.parse("2026-05-13T10:15:30Z"),
                        Map.of("name", "Trip to Japan")
                ));

        mockMvc.perform(get("/api/v1/runtime/templates/travel-planner/records/REC-123")
                        .with(jwt().jwt(jwt -> jwt.subject("user-001"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicId").value("REC-123"));

        verify(runtimeTemplateBffService).getRecord("travel-planner", "REC-123");
    }

    @Test
    void backendTemplateAdminConflictReturnsStableConflictError() throws Exception {
        given(templateAdminBffService.createDraft(org.mockito.ArgumentMatchers.any()))
                .willThrow(HttpClientErrorException.create(
                        HttpStatus.CONFLICT,
                        "Conflict",
                        HttpHeaders.EMPTY,
                        new byte[0],
                        StandardCharsets.UTF_8
                ));

        mockMvc.perform(post("/api/v1/template-admin/templates/drafts")
                        .with(jwt().jwt(jwt -> jwt.subject("user-001")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "templateId": "travel-planner",
                                  "name": "Travel Planner",
                                  "description": "Plan trips.",
                                  "recordType": "trip",
                                  "initialStatus": "planned",
                                  "fields": [],
                                  "statuses": []
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("conflict"))
                .andExpect(jsonPath("$.message").value("Template already exists or cannot be changed in the current lifecycle state."));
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
