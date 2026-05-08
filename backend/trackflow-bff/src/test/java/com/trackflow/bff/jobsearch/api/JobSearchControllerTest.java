package com.trackflow.bff.jobsearch.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.bff.jobsearch.application.JobSearchBffService;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;

@WebMvcTest({JobSearchController.class, JobSearchMetadataController.class})
@AutoConfigureMockMvc(addFilters = false)
class JobSearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JobSearchBffService jobSearchBffService;

    @Test
    void listApplicationsReturnsJobSearchItems() throws Exception {
        given(jobSearchBffService.listApplications())
                .willReturn(List.of(new ApplicationSummaryResponse(
                        "app-001",
                        "APP-001",
                        "Backend Engineer @ Acme",
                        "Acme",
                        "Backend Engineer",
                        "saved",
                        OffsetDateTime.parse("2026-04-27T13:00:19Z"),
                        OffsetDateTime.parse("2026-04-27T13:05:00Z")
                )));

        mockMvc.perform(get("/api/v1/job-search/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].applicationId").value("app-001"))
                .andExpect(jsonPath("$[0].status").value("saved"));

        verify(jobSearchBffService).listApplications();
    }

    @Test
    void listStatusOptionsReturnsTheMvpStatusCatalog() throws Exception {
        given(jobSearchBffService.listStatusOptions())
                .willReturn(List.of(
                        new JobSearchStatusOptionResponse("saved", "Saved"),
                        new JobSearchStatusOptionResponse("interview", "Interview")
                ));

        mockMvc.perform(get("/api/v1/job-search/status-options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].value").value("saved"))
                .andExpect(jsonPath("$[1].label").value("Interview"));
    }

    @Test
    void getTemplateReturnsJobSearchMetadata() throws Exception {
        given(jobSearchBffService.getTemplate())
                .willReturn(new JobSearchTemplateResponse(
                        "job-search",
                        "Job Search",
                        "Track job applications through statuses, notes, and timeline events.",
                        List.of(new JobSearchTemplateFieldResponse("company", "Company", "text", true)),
                        List.of(new JobSearchStatusOptionResponse("saved", "Saved"))
                ));

        mockMvc.perform(get("/api/v1/job-search/template"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templateId").value("job-search"))
                .andExpect(jsonPath("$.fields[0].key").value("company"))
                .andExpect(jsonPath("$.statuses[0].value").value("saved"));
    }

    @Test
    void createApplicationReturnsCreatedResponse() throws Exception {
        given(jobSearchBffService.createApplication(org.mockito.ArgumentMatchers.any()))
                .willReturn(new ApplicationResponse(
                        "app-001",
                        "APP-001",
                        "Backend Engineer @ Acme",
                        "Acme",
                        "Backend Engineer",
                        "saved",
                        OffsetDateTime.parse("2026-04-27T13:00:19Z")
                ));

        mockMvc.perform(post("/api/v1/job-search/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "company": "Acme",
                                  "role": "Backend Engineer",
                                  "jobLink": "https://example.com/job",
                                  "notes": "Apply this week"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.applicationId").value("app-001"))
                .andExpect(jsonPath("$.publicId").value("APP-001"))
                .andExpect(jsonPath("$.status").value("saved"));

        verify(jobSearchBffService).createApplication(org.mockito.ArgumentMatchers.any(CreateApplicationRequest.class));
    }

    @Test
    void changeApplicationStatusReturnsCreatedResponse() throws Exception {
        given(jobSearchBffService.changeApplicationStatus(org.mockito.ArgumentMatchers.eq("app-001"), org.mockito.ArgumentMatchers.any()))
                .willReturn(new ApplicationStatusResponse(
                        "app-001",
                        "saved",
                        "applied",
                        OffsetDateTime.parse("2026-04-27T14:00:00Z")
                ));

        mockMvc.perform(post("/api/v1/job-search/applications/app-001/status-changes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetStatus": "applied"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentStatus").value("applied"));
    }

    @Test
    void changeApplicationStatusReturnsBadRequestWhenStatusIsUnsupported() throws Exception {
        given(jobSearchBffService.changeApplicationStatus(org.mockito.ArgumentMatchers.eq("app-001"), org.mockito.ArgumentMatchers.any()))
                .willThrow(new IllegalArgumentException(
                        "Unsupported Job Search status. Allowed values: saved, applied, interview, offer, rejected."
                ));

        mockMvc.perform(post("/api/v1/job-search/applications/app-001/status-changes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetStatus": "unexpected"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("bad_request"))
                .andExpect(jsonPath("$.message").value("Unsupported Job Search status. Allowed values: saved, applied, interview, offer, rejected."));
    }

    @Test
    void addApplicationNoteReturnsCreatedResponse() throws Exception {
        given(jobSearchBffService.addApplicationNote(org.mockito.ArgumentMatchers.eq("app-001"), org.mockito.ArgumentMatchers.any()))
                .willReturn(new ApplicationNoteResponse(
                        "note-001",
                        "app-001",
                        "Follow up tomorrow.",
                        OffsetDateTime.parse("2026-04-27T15:00:00Z")
                ));

        mockMvc.perform(post("/api/v1/job-search/applications/app-001/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "text": "Follow up tomorrow."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.noteId").value("note-001"));
    }

    @Test
    void getApplicationTimelineReturnsEntries() throws Exception {
        given(jobSearchBffService.getApplicationTimeline("app-001"))
                .willReturn(List.of(new ApplicationTimelineEntryResponse(
                        "evt-001",
                        "application.created",
                        "event",
                        OffsetDateTime.parse("2026-04-27T13:00:19Z"),
                        "Application created",
                        "Created Backend Engineer @ Acme."
                )));

        mockMvc.perform(get("/api/v1/job-search/applications/app-001/timeline"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].entryType").value("application.created"));
    }

    @Test
    void createApplicationReturnsBadRequestWhenBodyIsInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/job-search/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "Backend Engineer"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_error"));

        verifyNoInteractions(jobSearchBffService);
    }
}
