package com.trackflow.bff.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.trackflow.bff.runtime.api.CreateRuntimeRecordRequest;
import com.trackflow.bff.runtime.api.RuntimeRecordListResponse;
import com.trackflow.bff.runtime.api.RuntimeRecordResponse;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RuntimeTemplateBffServiceTest {

    private MockRestServiceServer server;
    private RuntimeTemplateBffService runtimeTemplateBffService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        runtimeTemplateBffService = new RuntimeTemplateBffService(builder, "http://localhost:8096");
    }

    @Test
    void createRecordProxiesBackendRuntimeCreation() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "fieldValues": {
                            "name": "Trip to Japan",
                            "owner": "Martin"
                          }
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "recordId": "internal-uuid-123",
                          "publicId": "REC-123",
                          "templateId": "travel-planner",
                          "templateVersion": 1,
                          "recordType": "travel-plan",
                          "status": "planned",
                          "createdAt": "2026-05-13T10:15:30Z",
                          "fieldValues": {
                            "name": "Trip to Japan",
                            "owner": "Martin"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        RuntimeRecordResponse response = runtimeTemplateBffService.createRecord(
                "travel-planner",
                new CreateRuntimeRecordRequest(Map.of("name", "Trip to Japan", "owner", "Martin"))
        );

        assertThat(response.publicId()).isEqualTo("REC-123");
        assertThat(response.templateId()).isEqualTo("travel-planner");
        assertThat(response.recordType()).isEqualTo("travel-plan");
        assertThat(response.fieldValues()).containsEntry("name", "Trip to Japan");
        server.verify();
    }

    @Test
    void listRecordsProxiesBackendRuntimeList() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "records": [
                            {
                              "publicId": "REC-200",
                              "templateId": "travel-planner",
                              "templateVersion": 1,
                              "recordType": "travel-plan",
                              "status": "booked",
                              "createdAt": "2026-05-13T11:00:00Z",
                              "fieldValues": {
                                "name": "Trip to Japan"
                              }
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        RuntimeRecordListResponse response = runtimeTemplateBffService.listRecords("travel-planner");

        assertThat(response.records()).hasSize(1);
        assertThat(response.records().getFirst().publicId()).isEqualTo("REC-200");
        server.verify();
    }

    @Test
    void getRecordProxiesBackendRuntimeDetail() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records/REC-200"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "publicId": "REC-200",
                          "templateId": "travel-planner",
                          "templateVersion": 1,
                          "recordType": "travel-plan",
                          "status": "booked",
                          "createdAt": "2026-05-13T11:00:00Z",
                          "fieldValues": {
                            "name": "Trip to Japan",
                            "owner": "Martin"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        RuntimeRecordResponse response = runtimeTemplateBffService.getRecord("travel-planner", "REC-200");

        assertThat(response.publicId()).isEqualTo("REC-200");
        assertThat(response.fieldValues()).containsEntry("owner", "Martin");
        server.verify();
    }

    @Test
    void templateNotFoundIsMappedWithoutBackendTextDependency() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/missing/records"))
                .andRespond(withResourceNotFound());

        assertThatThrownBy(() -> runtimeTemplateBffService.createRecord(
                "missing",
                new CreateRuntimeRecordRequest(Map.of("name", "Trip to Japan"))
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.status()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(exception.code()).isEqualTo("template_not_found");
                });

        server.verify();
    }

    @Test
    void missingRuntimeRecordIsMappedCleanly() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records/REC-404"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .body("{\"detail\":\"Runtime record not found: REC-404\"}")
                        .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> runtimeTemplateBffService.getRecord("travel-planner", "REC-404"))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.status()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(exception.code()).isEqualTo("runtime_record_not_found");
                });

        server.verify();
    }

    @Test
    void missingTemplateForDetailIsMappedCleanly() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/missing/records/REC-404"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .body("{\"detail\":\"Template not found: missing\"}")
                        .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> runtimeTemplateBffService.getRecord("missing", "REC-404"))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.status()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(exception.code()).isEqualTo("template_not_found");
                });

        server.verify();
    }

    @Test
    void draftOrArchivedTemplateRejectionIsMappedAsRuntimeLifecycleConflict() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records"))
                .andRespond(withStatus(HttpStatus.CONFLICT));

        assertThatThrownBy(() -> runtimeTemplateBffService.createRecord(
                "travel-planner",
                new CreateRuntimeRecordRequest(Map.of("name", "Trip to Japan"))
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.status()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(exception.code()).isEqualTo("template_not_runtime_usable");
                });

        server.verify();
    }

    @Test
    void listDraftOrArchivedTemplateRejectionIsMappedAsRuntimeLifecycleConflict() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.CONFLICT));

        assertThatThrownBy(() -> runtimeTemplateBffService.listRecords("travel-planner"))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.status()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(exception.code()).isEqualTo("template_not_runtime_usable");
                });

        server.verify();
    }

    @Test
    void validationFailuresAreMappedAsRuntimeValidationErrors() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records"))
                .andRespond(withBadRequest());

        assertThatThrownBy(() -> runtimeTemplateBffService.createRecord(
                "travel-planner",
                new CreateRuntimeRecordRequest(Map.of("unsupported", "value"))
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.status()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.code()).isEqualTo("validation_error");
                });

        server.verify();
    }
}
