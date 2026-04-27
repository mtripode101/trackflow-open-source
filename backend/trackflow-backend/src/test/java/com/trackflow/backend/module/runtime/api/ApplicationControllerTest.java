package com.trackflow.backend.module.runtime.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.backend.module.runtime.application.ApplicationService;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;

@WebMvcTest(ApplicationController.class)
class ApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ApplicationService applicationService;

    @Test
    void createApplicationReturnsCreatedResponse() throws Exception {
        given(applicationService.createApplication(org.mockito.ArgumentMatchers.any()))
                .willReturn(new ApplicationResponse(
                        "app-001",
                        "APP-001",
                        "Backend Engineer @ Acme",
                        "Acme",
                        "Backend Engineer",
                        "saved",
                        OffsetDateTime.parse("2026-04-27T13:00:19Z")
                ));

        mockMvc.perform(post("/api/v1/internal/job-search/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "workspaceId": "ws-001",
                                  "moduleInstanceId": "mod-001",
                                  "company": "Acme",
                                  "role": "Backend Engineer",
                                  "jobLink": "https://example.com/job",
                                  "notes": "Apply this week",
                                  "actorId": "user-001",
                                  "correlationId": "corr-001"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.applicationId").value("app-001"))
                .andExpect(jsonPath("$.publicId").value("APP-001"))
                .andExpect(jsonPath("$.status").value("saved"));

        verify(applicationService).createApplication(org.mockito.ArgumentMatchers.any(CreateApplicationRequest.class));
    }

    @Test
    void createApplicationReturnsBadRequestWhenBodyIsInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/internal/job-search/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "workspaceId": "ws-001",
                                  "moduleInstanceId": "mod-001",
                                  "role": "Backend Engineer",
                                  "actorId": "user-001",
                                  "correlationId": "corr-001"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(applicationService);
    }

    @Test
    void listApplicationsReturnsRecordItems() throws Exception {
        given(applicationService.listApplications("ws-001", "mod-001"))
                .willReturn(List.of(new RecordListItemResponse(
                        "app-001",
                        "APP-001",
                        "Backend Engineer @ Acme",
                        "application",
                        "saved",
                        OffsetDateTime.parse("2026-04-27T13:00:19Z"),
                        OffsetDateTime.parse("2026-04-27T13:05:00Z"),
                        Map.of("company", "Acme", "role", "Backend Engineer")
                )));

        mockMvc.perform(get("/api/v1/internal/job-search/applications")
                        .param("workspaceId", "ws-001")
                        .param("moduleInstanceId", "mod-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].recordId").value("app-001"))
                .andExpect(jsonPath("$[0].status").value("saved"))
                .andExpect(jsonPath("$[0].fields.company").value("Acme"));

        verify(applicationService).listApplications("ws-001", "mod-001");
    }
}
