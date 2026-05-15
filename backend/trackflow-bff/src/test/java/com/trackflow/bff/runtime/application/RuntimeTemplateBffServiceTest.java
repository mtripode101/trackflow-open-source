package com.trackflow.bff.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.trackflow.bff.jobsearch.application.AuthenticatedRuntimeContext;
import com.trackflow.bff.jobsearch.application.AuthenticatedRuntimeContextResolver;
import com.trackflow.bff.runtime.api.ChangeRuntimeRecordStatusRequest;
import com.trackflow.bff.runtime.api.CreateRuntimeNoteRequest;
import com.trackflow.bff.runtime.api.CreateRuntimeRecordRequest;
import com.trackflow.bff.runtime.api.RuntimeRecordListResponse;
import com.trackflow.bff.runtime.api.RuntimeRecordResponse;
import com.trackflow.bff.runtime.api.RuntimeTimelineItemResponse;
import com.trackflow.bff.runtime.api.RuntimeTimelineResponse;
import com.trackflow.bff.runtime.api.UpdateRuntimeRecordRequest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RuntimeTemplateBffServiceTest {

    private static final AuthenticatedRuntimeContext AUTHENTICATED_RUNTIME_CONTEXT =
            new AuthenticatedRuntimeContext("user-001", "workspace-123", "module-456", "travel-planner");

    private MockRestServiceServer server;
    private RuntimeTemplateBffService runtimeTemplateBffService;
    private AuthenticatedRuntimeContextResolver runtimeContextResolver;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        runtimeContextResolver = mock(AuthenticatedRuntimeContextResolver.class);
        when(runtimeContextResolver.resolve("travel-planner")).thenReturn(AUTHENTICATED_RUNTIME_CONTEXT);
        when(runtimeContextResolver.resolve("missing")).thenReturn(
                new AuthenticatedRuntimeContext("user-001", "workspace-123", "module-456", "missing")
        );
        runtimeTemplateBffService = new RuntimeTemplateBffService(builder, runtimeContextResolver, "http://localhost:8096");
    }

    @Test
    void createRecordProxiesBackendRuntimeCreation() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "workspaceId": "workspace-123",
                          "moduleInstanceId": "module-456",
                          "actorId": "user-001",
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
        verify(runtimeContextResolver).resolve("travel-planner");
        server.verify();
    }

    @Test
    void listRecordsProxiesBackendRuntimeList() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records?workspaceId=workspace-123&moduleInstanceId=module-456"))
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
        verify(runtimeContextResolver).resolve("travel-planner");
        server.verify();
    }

    @Test
    void getRecordProxiesBackendRuntimeDetail() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records/REC-200?workspaceId=workspace-123&moduleInstanceId=module-456"))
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
        verify(runtimeContextResolver).resolve("travel-planner");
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
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records/REC-404?workspaceId=workspace-123&moduleInstanceId=module-456"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .body("""
                                {
                                  "code": "runtime_record_not_found",
                                  "message": "Runtime record not found.",
                                  "fieldErrors": []
                                }
                                """)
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
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/missing/records/REC-404?workspaceId=workspace-123&moduleInstanceId=module-456"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .body("""
                                {
                                  "code": "template_not_found",
                                  "message": "Template not found.",
                                  "fieldErrors": []
                                }
                                """)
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
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records?workspaceId=workspace-123&moduleInstanceId=module-456"))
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
    void validationFailuresPreserveBackendRuntimeFieldErrors() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records"))
                .andRespond(withBadRequest()
                        .body("""
                                {
                                  "code": "runtime_required_field_missing",
                                  "message": "Runtime record is missing required fields.",
                                  "fieldErrors": [
                                    {"field": "name", "message": "Name is required."}
                                  ]
                                }
                                """)
                        .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> runtimeTemplateBffService.createRecord(
                "travel-planner",
                new CreateRuntimeRecordRequest(Map.of("unsupported", "value"))
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.status()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.code()).isEqualTo("runtime_required_field_missing");
                    assertThat(exception.fieldErrors()).hasSize(1);
                    assertThat(exception.fieldErrors().getFirst().field()).isEqualTo("name");
                    assertThat(exception.fieldErrors().getFirst().message()).isEqualTo("Name is required.");
                });

        server.verify();
    }

    @Test
    void invalidSelectOptionPreservesStructuredFieldError() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records"))
                .andRespond(withBadRequest()
                        .body("""
                                {
                                  "code": "invalid_select_option",
                                  "message": "Runtime record validation failed.",
                                  "fieldErrors": [
                                    {"field": "category", "message": "Selected value is not allowed."}
                                  ]
                                }
                                """)
                        .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> runtimeTemplateBffService.createRecord(
                "travel-planner",
                new CreateRuntimeRecordRequest(Map.of("category", "invalid"))
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.status()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.code()).isEqualTo("invalid_select_option");
                    assertThat(exception.fieldErrors()).singleElement().satisfies(fieldError -> {
                        assertThat(fieldError.field()).isEqualTo("category");
                        assertThat(fieldError.message()).isEqualTo("Selected value is not allowed.");
                    });
                });

        server.verify();
    }

    @Test
    void changeStatusProxiesBackendRuntimeStatusTransition() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records/REC-200/status"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "workspaceId": "workspace-123",
                          "moduleInstanceId": "module-456",
                          "actorId": "user-001",
                          "status": "booked"
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "publicId": "REC-200",
                          "templateId": "travel-planner",
                          "templateVersion": 1,
                          "recordType": "travel-plan",
                          "status": "booked",
                          "createdAt": "2026-05-13T10:15:30Z",
                          "fieldValues": {
                            "name": "Trip to Japan"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        RuntimeRecordResponse response = runtimeTemplateBffService.changeStatus(
                "travel-planner",
                "REC-200",
                new ChangeRuntimeRecordStatusRequest("booked")
        );

        assertThat(response.publicId()).isEqualTo("REC-200");
        assertThat(response.status()).isEqualTo("booked");
        verify(runtimeContextResolver).resolve("travel-planner");
        server.verify();
    }

    @Test
    void changeStatusPreservesStructuredRuntimeErrors() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records/REC-200/status"))
                .andRespond(withBadRequest()
                        .body("""
                                {
                                  "code": "invalid_runtime_status",
                                  "message": "Runtime status is not defined by this template.",
                                  "fieldErrors": [
                                    {"field": "status", "message": "Status is not allowed for this template."}
                                  ]
                                }
                                """)
                        .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> runtimeTemplateBffService.changeStatus(
                "travel-planner",
                "REC-200",
                new ChangeRuntimeRecordStatusRequest("cancelled")
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.status()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.code()).isEqualTo("invalid_runtime_status");
                    assertThat(exception.fieldErrors()).singleElement().satisfies(fieldError -> {
                        assertThat(fieldError.field()).isEqualTo("status");
                        assertThat(fieldError.message()).isEqualTo("Status is not allowed for this template.");
                    });
                });

        server.verify();
    }

    @Test
    void updateRecordProxiesBackendRuntimeEdit() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records/REC-200"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(content().json("""
                        {
                          "workspaceId": "workspace-123",
                          "moduleInstanceId": "module-456",
                          "actorId": "user-001",
                          "fieldValues": {
                            "name": "Trip to Mendoza",
                            "category": "business"
                          }
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "publicId": "REC-200",
                          "templateId": "travel-planner",
                          "templateVersion": 1,
                          "recordType": "travel-plan",
                          "status": "booked",
                          "createdAt": "2026-05-13T10:15:30Z",
                          "fieldValues": {
                            "name": "Trip to Mendoza",
                            "category": "business"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        RuntimeRecordResponse response = runtimeTemplateBffService.updateRecord(
                "travel-planner",
                "REC-200",
                new UpdateRuntimeRecordRequest(Map.of("name", "Trip to Mendoza", "category", "business"))
        );

        assertThat(response.publicId()).isEqualTo("REC-200");
        assertThat(response.status()).isEqualTo("booked");
        assertThat(response.fieldValues()).containsEntry("name", "Trip to Mendoza");
        verify(runtimeContextResolver).resolve("travel-planner");
        server.verify();
    }

    @Test
    void updateRecordPreservesStructuredFieldErrors() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records/REC-200"))
                .andRespond(withBadRequest()
                        .body("""
                                {
                                  "code": "missing_required_field",
                                  "message": "Runtime record is missing required fields.",
                                  "fieldErrors": [
                                    {"field": "name", "message": "Name is required."}
                                  ]
                                }
                                """)
                        .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> runtimeTemplateBffService.updateRecord(
                "travel-planner",
                "REC-200",
                new UpdateRuntimeRecordRequest(Map.of("category", "business"))
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.status()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.code()).isEqualTo("missing_required_field");
                    assertThat(exception.fieldErrors()).singleElement().satisfies(fieldError -> {
                        assertThat(fieldError.field()).isEqualTo("name");
                        assertThat(fieldError.message()).isEqualTo("Name is required.");
                    });
                });

        server.verify();
    }

    @Test
    void getTimelineProxiesBackendRuntimeTimeline() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records/REC-200/timeline?workspaceId=workspace-123&moduleInstanceId=module-456"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "items": [
                            {
                              "type": "runtime_record_created",
                              "createdAt": "2026-05-13T10:15:30Z",
                              "actor": "user-001",
                              "message": "Created runtime record",
                              "metadata": {}
                            },
                            {
                              "type": "runtime_status_changed",
                              "createdAt": "2026-05-13T10:20:30Z",
                              "actor": "user-001",
                              "message": "Changed status: planned -> booked",
                              "metadata": {
                                "previousStatus": "planned",
                                "newStatus": "booked"
                              }
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        RuntimeTimelineResponse response = runtimeTemplateBffService.getTimeline("travel-planner", "REC-200");

        assertThat(response.items()).hasSize(2);
        assertThat(response.items().get(1).type()).isEqualTo("runtime_status_changed");
        assertThat(response.items().get(1).metadata()).containsEntry("newStatus", "booked");
        verify(runtimeContextResolver).resolve("travel-planner");
        server.verify();
    }

    @Test
    void addNoteProxiesBackendRuntimeNoteCreation() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records/REC-200/notes"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "workspaceId": "workspace-123",
                          "moduleInstanceId": "module-456",
                          "actorId": "user-001",
                          "note": "Flight booked for June."
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "type": "runtime_note_added",
                          "createdAt": "2026-05-13T10:25:30Z",
                          "actor": "user-001",
                          "message": "Added note: Flight booked for June.",
                          "metadata": {
                            "note": "Flight booked for June."
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        RuntimeTimelineItemResponse response = runtimeTemplateBffService.addNote(
                "travel-planner",
                "REC-200",
                new CreateRuntimeNoteRequest("Flight booked for June.")
        );

        assertThat(response.type()).isEqualTo("runtime_note_added");
        assertThat(response.message()).contains("Flight booked for June.");
        verify(runtimeContextResolver).resolve("travel-planner");
        server.verify();
    }

    @Test
    void addNotePreservesStructuredRuntimeErrors() {
        server.expect(requestTo("http://localhost:8096/api/v1/internal/runtime/templates/travel-planner/records/REC-200/notes"))
                .andRespond(withBadRequest()
                        .body("""
                                {
                                  "code": "runtime_note_required",
                                  "message": "Runtime note is required.",
                                  "fieldErrors": [
                                    {"field": "note", "message": "Note is required."}
                                  ]
                                }
                                """)
                        .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> runtimeTemplateBffService.addNote(
                "travel-planner",
                "REC-200",
                new CreateRuntimeNoteRequest(" ")
        ))
                .isInstanceOf(RuntimeApiException.class)
                .satisfies(error -> {
                    RuntimeApiException exception = (RuntimeApiException) error;
                    assertThat(exception.status()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.code()).isEqualTo("runtime_note_required");
                    assertThat(exception.fieldErrors()).singleElement().satisfies(fieldError -> {
                        assertThat(fieldError.field()).isEqualTo("note");
                        assertThat(fieldError.message()).isEqualTo("Note is required.");
                    });
                });

        server.verify();
    }
}
