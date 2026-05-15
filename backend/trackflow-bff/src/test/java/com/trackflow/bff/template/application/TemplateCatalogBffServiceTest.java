package com.trackflow.bff.template.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.trackflow.bff.template.api.TemplateDetailResponse;
import com.trackflow.bff.template.api.TemplateSummaryResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TemplateCatalogBffServiceTest {

    private MockRestServiceServer server;
    private TemplateCatalogBffService templateCatalogBffService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        templateCatalogBffService = new TemplateCatalogBffService(builder, "http://localhost:8096");
    }

    @Test
    void listTemplatesReturnsPublicSafeActiveTemplates() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/templates"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [
                          {
                            "templateId": "job-search",
                            "templateVersion": 1,
                            "name": "Job Search",
                            "description": "Track job applications through statuses, notes, and timeline events."
                          },
                          {
                            "templateId": "project-tracker",
                            "templateVersion": 1,
                            "name": "Project Tracker",
                            "description": "Track projects through planning, execution, review, and completion."
                          }
                        ]
                        """, MediaType.APPLICATION_JSON));

        List<TemplateSummaryResponse> templates = templateCatalogBffService.listTemplates();

        assertThat(templates)
                .extracting(template -> template.templateId() + ":" + template.templateVersion() + ":" + template.name() + ":" + template.lifecycleStatus())
                .containsExactly("job-search:1:Job Search:active", "project-tracker:1:Project Tracker:active");
        server.verify();
    }

    @Test
    void getTemplateReturnsActiveTemplateDetail() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/templates/job-search"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "templateId": "job-search",
                          "name": "Job Search",
                          "description": "Track job applications through statuses, notes, and timeline events.",
                          "fields": [
                            {
                              "key": "company",
                              "label": "Company",
                              "type": "text",
                              "required": true,
                              "options": []
                            }
                          ],
                          "statuses": [
                            {
                              "value": "saved",
                              "label": "Saved"
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        TemplateDetailResponse template = templateCatalogBffService.getTemplate("job-search");

        assertThat(template.templateId()).isEqualTo("job-search");
        assertThat(template.lifecycleStatus()).isEqualTo("active");
        assertThat(template.fields()).hasSize(1);
        assertThat(template.fields().getFirst().options()).isEmpty();
        assertThat(template.statuses()).hasSize(1);
        server.verify();
    }

    @Test
    void getTemplateForwardsSelectOptions() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/templates/travel-planner"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "templateId": "travel-planner",
                          "name": "Travel Planner",
                          "description": "Plan trips with a select field.",
                          "fields": [
                            {
                              "key": "phase",
                              "label": "Phase",
                              "type": "select",
                              "required": true,
                              "options": [
                                { "value": "planning", "label": "Planning" },
                                { "value": "booked", "label": "Booked" }
                              ]
                            }
                          ],
                          "statuses": [
                            {
                              "value": "planning",
                              "label": "Planning"
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        TemplateDetailResponse template = templateCatalogBffService.getTemplate("travel-planner");

        assertThat(template.fields().getFirst().options())
                .extracting(option -> option.value() + ":" + option.label())
                .containsExactly("planning:Planning", "booked:Booked");
        server.verify();
    }
}
