package com.trackflow.bff.template.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trackflow.bff.template.api.CreateTemplateDraftFieldRequest;
import com.trackflow.bff.template.api.CreateTemplateDraftRequest;
import com.trackflow.bff.template.api.CreateTemplateDraftStatusRequest;
import com.trackflow.bff.template.api.TemplatePublicationResponse;
import com.trackflow.bff.template.api.TemplateValidationResultResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TemplateAdminBffServiceTest {

    private MockRestServiceServer server;
    private TemplateAdminBffService templateAdminBffService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        templateAdminBffService = new TemplateAdminBffService(builder, "http://localhost:8096", new ObjectMapper());
    }

    @Test
    void createDraftProxiesBackendDraftCreation() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/template-admin/templates/drafts"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {
                          "templateId": "reading-list",
                          "templateVersion": 1,
                          "lifecycleStatus": "draft",
                          "name": "Reading List",
                          "description": "Track books to read.",
                          "recordType": "reading",
                          "initialStatus": "planned",
                          "fields": [],
                          "statuses": []
                        }
                        """, MediaType.APPLICATION_JSON));

        var response = templateAdminBffService.createDraft(validDraftRequest());

        assertThat(response.templateId()).isEqualTo("reading-list");
        assertThat(response.lifecycleStatus()).isEqualTo("draft");
        server.verify();
    }

    @Test
    void updateDraftProxiesBackendDraftUpdate() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/template-admin/templates/reading-list/draft"))
                .andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess("""
                        {
                          "templateId": "reading-list",
                          "templateVersion": 1,
                          "lifecycleStatus": "draft",
                          "name": "Reading List Updated",
                          "description": "Track books to read.",
                          "recordType": "reading",
                          "initialStatus": "planned",
                          "fields": [],
                          "statuses": []
                        }
                        """, MediaType.APPLICATION_JSON));

        var response = templateAdminBffService.updateDraft("reading-list", validDraftRequest());

        assertThat(response.name()).isEqualTo("Reading List Updated");
        server.verify();
    }

    @Test
    void validateDraftReturnsStructuredErrors() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/template-admin/templates/reading-list/validate"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {
                          "valid": false,
                          "errors": [
                            {
                              "code": "missing_fields",
                              "field": "fields",
                              "message": "At least one field is required."
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        TemplateValidationResultResponse response = templateAdminBffService.validateDraft("reading-list");

        assertThat(response.valid()).isFalse();
        assertThat(response.errors()).hasSize(1);
        server.verify();
    }

    @Test
    void publishDraftReturnsStructuredBadRequestPayload() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/template-admin/templates/reading-list/publish"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withBadRequest().body("""
                        {
                          "published": false,
                          "validation": {
                            "valid": false,
                            "errors": [
                              {
                                "code": "missing_statuses",
                                "field": "statuses",
                                "message": "At least one status is required."
                              }
                            ]
                          },
                          "template": null
                        }
                        """).contentType(MediaType.APPLICATION_JSON));

        TemplatePublicationResponse response = templateAdminBffService.publishDraft("reading-list");

        assertThat(response.published()).isFalse();
        assertThat(response.validation().errors()).hasSize(1);
        server.verify();
    }

    private CreateTemplateDraftRequest validDraftRequest() {
        return new CreateTemplateDraftRequest(
                "reading-list",
                "Reading List Updated",
                "Track books to read.",
                "reading",
                "planned",
                List.of(new CreateTemplateDraftFieldRequest("title", "Title", "text", true, 1, List.of())),
                List.of(new CreateTemplateDraftStatusRequest("planned", "Planned", 1))
        );
    }
}
