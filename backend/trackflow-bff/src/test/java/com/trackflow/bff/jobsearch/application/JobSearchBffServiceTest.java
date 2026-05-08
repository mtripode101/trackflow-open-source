package com.trackflow.bff.jobsearch.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.trackflow.bff.jobsearch.api.ApplicationNoteResponse;
import com.trackflow.bff.jobsearch.api.ApplicationResponse;
import com.trackflow.bff.jobsearch.api.ApplicationStatusResponse;
import com.trackflow.bff.jobsearch.api.ApplicationSummaryResponse;
import com.trackflow.bff.jobsearch.api.ApplicationTimelineEntryResponse;
import com.trackflow.bff.jobsearch.api.ChangeApplicationStatusRequest;
import com.trackflow.bff.jobsearch.api.CreateApplicationNoteRequest;
import com.trackflow.bff.jobsearch.api.CreateApplicationRequest;
import com.trackflow.bff.jobsearch.api.JobSearchTemplateResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@ExtendWith(MockitoExtension.class)
class JobSearchBffServiceTest {

    private MockRestServiceServer server;

    @Mock
    private AuthenticatedRuntimeContextResolver runtimeContextResolver;

    private JobSearchBffService jobSearchBffService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        lenient().when(runtimeContextResolver.resolve()).thenReturn(new AuthenticatedRuntimeContext(
                "user-001",
                "ws-001",
                "mod-001",
                "job-search"
        ));
        jobSearchBffService = new JobSearchBffService(
                builder,
                new JobSearchTemplateContext(),
                runtimeContextResolver,
                "http://localhost:8096"
        );
    }

    @Test
    void getTemplateReturnsBackendTemplateMetadataInJobSearchShape() {
        expectTemplateRequest();

        JobSearchTemplateResponse response = jobSearchBffService.getTemplate();

        assertThat(response.templateId()).isEqualTo("job-search");
        assertThat(response.name()).isEqualTo("Job Search");
        assertThat(response.fields())
                .extracting(field -> field.key() + ":" + field.label())
                .containsExactly(
                        "company:Company",
                        "role:Role",
                        "jobLink:Job Link",
                        "notes:Initial Notes"
                );
        assertThat(response.statuses())
                .extracting(option -> option.value() + ":" + option.label())
                .containsExactly(
                        "saved:Saved",
                        "applied:Applied",
                        "interview:Interview",
                        "offer:Offer",
                        "rejected:Rejected"
                );
        server.verify();
    }

    @Test
    void jobSearchTemplateContextUsesNormalizedTemplateIdentityAndVersion() {
        JobSearchTemplateContext context = new JobSearchTemplateContext();

        assertThat(context.templateId()).isEqualTo("job-search");
        assertThat(context.templateVersion()).isEqualTo(1);
    }

    @Test
    void listStatusOptionsReturnsStatusesFromTemplateMetadata() {
        expectTemplateRequest();

        assertThat(jobSearchBffService.listStatusOptions())
                .extracting(option -> option.value() + ":" + option.label())
                .containsExactly(
                        "saved:Saved",
                        "applied:Applied",
                        "interview:Interview",
                        "offer:Offer",
                        "rejected:Rejected"
                );
        server.verify();
    }

    @Test
    void createApplicationForwardsRequestWithAuthenticatedRuntimeContext() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/job-search/applications"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().string(allOf(
                        containsString("\"workspaceId\":\"ws-001\""),
                        containsString("\"moduleInstanceId\":\"mod-001\""),
                        containsString("\"actorId\":\"user-001\""),
                        containsString("\"company\":\"Acme\""),
                        containsString("\"role\":\"Backend Engineer\""),
                        containsString("\"jobLink\":\"https://example.com/job\""),
                        containsString("\"notes\":\"Apply this week\""),
                        containsString("\"correlationId\":\"")
                )))
                .andRespond(withSuccess("""
                        {
                          "applicationId": "app-001",
                          "publicId": "APP-001",
                          "title": "Backend Engineer @ Acme",
                          "company": "Acme",
                          "role": "Backend Engineer",
                          "status": "saved",
                          "createdAt": "2026-04-27T13:00:19Z"
                        }
                        """, MediaType.APPLICATION_JSON));

        ApplicationResponse response = jobSearchBffService.createApplication(new CreateApplicationRequest(
                "Acme",
                "Backend Engineer",
                "https://example.com/job",
                "Apply this week"
        ));

        assertThat(response.applicationId()).isEqualTo("app-001");
        assertThat(response.status()).isEqualTo("saved");
        verify(runtimeContextResolver).resolve();
        server.verify();
    }

    @Test
    void listApplicationsMapsGenericBackendRecordsToJobSearchItems() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/job-search/applications?workspaceId=ws-001&moduleInstanceId=mod-001"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [
                          {
                            "recordId": "app-001",
                            "publicId": "APP-001",
                            "title": "Backend Engineer @ Acme",
                            "recordType": "application",
                            "status": "saved",
                            "createdAt": "2026-04-27T13:00:19Z",
                            "updatedAt": "2026-04-27T13:05:00Z",
                            "fields": {
                              "company": "Acme",
                              "role": "Backend Engineer"
                            }
                          }
                        ]
                        """, MediaType.APPLICATION_JSON));

        List<ApplicationSummaryResponse> response = jobSearchBffService.listApplications();

        assertThat(response).hasSize(1);
        assertThat(response.get(0).applicationId()).isEqualTo("app-001");
        assertThat(response.get(0).company()).isEqualTo("Acme");
        verify(runtimeContextResolver).resolve();
        server.verify();
    }

    @Test
    void changeApplicationStatusForwardsToGenericRuntimeEndpoint() {
        expectTemplateRequest();

        server.expect(requestTo("http://localhost:8096/api/v1/internal/records/app-001/status-changes"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(allOf(
                        containsString("\"workspaceId\":\"ws-001\""),
                        containsString("\"moduleInstanceId\":\"mod-001\""),
                        containsString("\"targetStatus\":\"applied\""),
                        containsString("\"actorId\":\"user-001\"")
                )))
                .andRespond(withSuccess("""
                        {
                          "recordId": "app-001",
                          "recordType": "application",
                          "previousStatus": "saved",
                          "currentStatus": "applied",
                          "changedAt": "2026-04-27T14:00:00Z"
                        }
                        """, MediaType.APPLICATION_JSON));

        ApplicationStatusResponse response = jobSearchBffService.changeApplicationStatus(
                "app-001",
                new ChangeApplicationStatusRequest("applied")
        );

        assertThat(response.applicationId()).isEqualTo("app-001");
        assertThat(response.currentStatus()).isEqualTo("applied");
        verify(runtimeContextResolver).resolve();
        server.verify();
    }

    @Test
    void changeApplicationStatusRejectsUnsupportedStatusesBeforeCallingTheBackend() {
        expectTemplateRequest();

        assertThatThrownBy(() -> jobSearchBffService.changeApplicationStatus(
                "app-001",
                new ChangeApplicationStatusRequest("unknown")
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unsupported Job Search status. Allowed values: saved, applied, interview, offer, rejected.");
        server.verify();
    }

    @Test
    void addApplicationNoteForwardsToGenericRuntimeEndpoint() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/records/app-001/notes"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(allOf(
                        containsString("\"workspaceId\":\"ws-001\""),
                        containsString("\"moduleInstanceId\":\"mod-001\""),
                        containsString("\"text\":\"Follow up tomorrow.\""),
                        containsString("\"actorId\":\"user-001\"")
                )))
                .andRespond(withSuccess("""
                        {
                          "noteId": "note-001",
                          "recordId": "app-001",
                          "recordType": "application",
                          "text": "Follow up tomorrow.",
                          "createdAt": "2026-04-27T15:00:00Z"
                        }
                        """, MediaType.APPLICATION_JSON));

        ApplicationNoteResponse response = jobSearchBffService.addApplicationNote(
                "app-001",
                new CreateApplicationNoteRequest("Follow up tomorrow.")
        );

        assertThat(response.noteId()).isEqualTo("note-001");
        assertThat(response.applicationId()).isEqualTo("app-001");
        verify(runtimeContextResolver).resolve();
        server.verify();
    }

    @Test
    void getApplicationTimelineMapsGenericRuntimeEntries() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/records/app-001/timeline?workspaceId=ws-001&moduleInstanceId=mod-001"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [
                          {
                            "entryId": "evt-001",
                            "entryType": "application.created",
                            "source": "event",
                            "occurredAt": "2026-04-27T13:00:19Z",
                            "title": "Application created",
                            "description": "Created Backend Engineer @ Acme."
                          }
                        ]
                        """, MediaType.APPLICATION_JSON));

        List<ApplicationTimelineEntryResponse> response = jobSearchBffService.getApplicationTimeline("app-001");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).entryType()).isEqualTo("application.created");
        verify(runtimeContextResolver).resolve();
        server.verify();
    }

    private void expectTemplateRequest() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/templates/job-search"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "templateId": "job-search",
                          "name": "Job Search",
                          "description": "Track job applications through statuses, notes, and timeline events.",
                          "fields": [
                            { "key": "company", "label": "Company", "type": "text", "required": true },
                            { "key": "role", "label": "Role", "type": "text", "required": true },
                            { "key": "jobLink", "label": "Job Link", "type": "url", "required": false },
                            { "key": "notes", "label": "Initial Notes", "type": "textarea", "required": false }
                          ],
                          "statuses": [
                            { "value": "saved", "label": "Saved" },
                            { "value": "applied", "label": "Applied" },
                            { "value": "interview", "label": "Interview" },
                            { "value": "offer", "label": "Offer" },
                            { "value": "rejected", "label": "Rejected" }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));
    }
}
