package com.trackflow.backend.module.runtime.api;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.backend.module.runtime.application.GenericRecordRuntimeService;
import com.trackflow.backend.module.runtime.application.RuntimeApiException;
import com.trackflow.backend.module.runtime.application.RuntimeFieldError;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RuntimeTemplateController.class)
class RuntimeTemplateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GenericRecordRuntimeService genericRecordRuntimeService;

    @Test
    void getRuntimeRecordReturnsPublicSafeResponse() throws Exception {
        given(genericRecordRuntimeService.getRecord("travel-planner", "REC-002", "workspace-123", "module-456"))
                .willReturn(new GenericRuntimeRecordSummaryResponse(
                        "REC-002",
                        "travel-planner",
                        1,
                        "travel-plan",
                        "booked",
                        "user-789",
                        "user-789",
                        OffsetDateTime.parse("2026-05-13T14:00:00Z"),
                        Map.of("name", "Trip to Japan", "owner", "Martin")
                ));

        mockMvc.perform(get("/api/v1/internal/runtime/templates/travel-planner/records/REC-002")
                        .queryParam("workspaceId", "workspace-123")
                        .queryParam("moduleInstanceId", "module-456"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicId").value("REC-002"))
                .andExpect(jsonPath("$.templateId").value("travel-planner"))
                .andExpect(jsonPath("$.status").value("booked"))
                .andExpect(jsonPath("$.fieldValues.name").value("Trip to Japan"))
                .andExpect(jsonPath("$.recordId").doesNotExist());

        verify(genericRecordRuntimeService).getRecord("travel-planner", "REC-002", "workspace-123", "module-456");
    }

    @Test
    void listRuntimeRecordsReturnsPublicSafeResponse() throws Exception {
        given(genericRecordRuntimeService.listRecords("travel-planner", "workspace-123", "module-456"))
                .willReturn(java.util.List.of(
                        new GenericRuntimeRecordSummaryResponse(
                                "REC-002",
                                "travel-planner",
                                1,
                                "travel-plan",
                                "booked",
                                "user-789",
                                "user-789",
                                OffsetDateTime.parse("2026-05-13T14:00:00Z"),
                                Map.of("name", "Trip to Japan")
                        )
                ));

        mockMvc.perform(get("/api/v1/internal/runtime/templates/travel-planner/records")
                        .queryParam("workspaceId", "workspace-123")
                        .queryParam("moduleInstanceId", "module-456"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.records[0].publicId").value("REC-002"))
                .andExpect(jsonPath("$.records[0].templateId").value("travel-planner"))
                .andExpect(jsonPath("$.records[0].status").value("booked"))
                .andExpect(jsonPath("$.records[0].fieldValues.name").value("Trip to Japan"))
                .andExpect(jsonPath("$.records[0].recordId").doesNotExist());

        verify(genericRecordRuntimeService).listRecords("travel-planner", "workspace-123", "module-456");
    }

    @Test
    void createRuntimeRecordReturnsCreatedResponse() throws Exception {
        given(genericRecordRuntimeService.createRecord(org.mockito.ArgumentMatchers.eq("travel-planner"), org.mockito.ArgumentMatchers.any()))
                .willReturn(new GenericRuntimeRecordResponse(
                        "rec-001",
                        "REC-001",
                        "travel-planner",
                        1,
                        "travel-plan",
                        "planned",
                        "user-789",
                        "user-789",
                        OffsetDateTime.parse("2026-05-13T13:00:00Z"),
                        Map.of("name", "Trip to Japan")
                ));

        mockMvc.perform(post("/api/v1/internal/runtime/templates/travel-planner/records")
                .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "workspaceId": "workspace-123",
                                  "moduleInstanceId": "module-456",
                                  "actorId": "user-789",
                                  "fieldValues": {
                                    "name": "Trip to Japan"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recordId").value("rec-001"))
                .andExpect(jsonPath("$.templateId").value("travel-planner"))
                .andExpect(jsonPath("$.recordType").value("travel-plan"))
                .andExpect(jsonPath("$.status").value("planned"))
                .andExpect(jsonPath("$.fieldValues.name").value("Trip to Japan"));

        verify(genericRecordRuntimeService)
                .createRecord(org.mockito.ArgumentMatchers.eq("travel-planner"), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void changeRuntimeRecordStatusReturnsPublicSafeResponse() throws Exception {
        given(genericRecordRuntimeService.changeStatus(
                org.mockito.ArgumentMatchers.eq("travel-planner"),
                org.mockito.ArgumentMatchers.eq("REC-002"),
                org.mockito.ArgumentMatchers.any()
        )).willReturn(new GenericRuntimeRecordSummaryResponse(
                "REC-002",
                "travel-planner",
                1,
                "travel-plan",
                "booked",
                "user-789",
                "user-789",
                OffsetDateTime.parse("2026-05-13T14:00:00Z"),
                Map.of("name", "Trip to Japan")
        ));

        mockMvc.perform(post("/api/v1/internal/runtime/templates/travel-planner/records/REC-002/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "workspaceId": "workspace-123",
                                  "moduleInstanceId": "module-456",
                                  "actorId": "user-789",
                                  "status": "booked"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicId").value("REC-002"))
                .andExpect(jsonPath("$.templateId").value("travel-planner"))
                .andExpect(jsonPath("$.status").value("booked"))
                .andExpect(jsonPath("$.recordId").doesNotExist());

        verify(genericRecordRuntimeService)
                .changeStatus(
                        org.mockito.ArgumentMatchers.eq("travel-planner"),
                        org.mockito.ArgumentMatchers.eq("REC-002"),
                        org.mockito.ArgumentMatchers.any()
                );
    }

    @Test
    void updateRuntimeRecordReturnsPublicSafeResponse() throws Exception {
        given(genericRecordRuntimeService.updateRecord(
                org.mockito.ArgumentMatchers.eq("travel-planner"),
                org.mockito.ArgumentMatchers.eq("REC-002"),
                org.mockito.ArgumentMatchers.any()
        )).willReturn(new GenericRuntimeRecordSummaryResponse(
                "REC-002",
                "travel-planner",
                1,
                "travel-plan",
                "booked",
                "user-789",
                "user-789",
                OffsetDateTime.parse("2026-05-13T14:00:00Z"),
                Map.of("name", "Trip to Mendoza")
        ));

        mockMvc.perform(put("/api/v1/internal/runtime/templates/travel-planner/records/REC-002")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "workspaceId": "workspace-123",
                                  "moduleInstanceId": "module-456",
                                  "actorId": "user-789",
                                  "fieldValues": {
                                    "name": "Trip to Mendoza"
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicId").value("REC-002"))
                .andExpect(jsonPath("$.templateId").value("travel-planner"))
                .andExpect(jsonPath("$.status").value("booked"))
                .andExpect(jsonPath("$.fieldValues.name").value("Trip to Mendoza"))
                .andExpect(jsonPath("$.recordId").doesNotExist());

        verify(genericRecordRuntimeService)
                .updateRecord(
                        org.mockito.ArgumentMatchers.eq("travel-planner"),
                        org.mockito.ArgumentMatchers.eq("REC-002"),
                        org.mockito.ArgumentMatchers.any()
                );
    }

    @Test
    void runtimeValidationErrorReturnsStructuredPayload() throws Exception {
        given(genericRecordRuntimeService.createRecord(org.mockito.ArgumentMatchers.eq("travel-planner"), org.mockito.ArgumentMatchers.any()))
                .willThrow(new RuntimeApiException(
                        HttpStatus.BAD_REQUEST,
                        "runtime_required_field_missing",
                        "Runtime record is missing required fields.",
                        java.util.List.of(new RuntimeFieldError("name", "Name is required."))
                ));

        mockMvc.perform(post("/api/v1/internal/runtime/templates/travel-planner/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "workspaceId": "workspace-123",
                                  "moduleInstanceId": "module-456",
                                  "actorId": "user-789",
                                  "fieldValues": {}
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("runtime_required_field_missing"))
                .andExpect(jsonPath("$.message").value("Runtime record is missing required fields."))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Name is required."));
    }

    @Test
    void runtimeRecordNotFoundReturnsStructuredPayload() throws Exception {
        given(genericRecordRuntimeService.getRecord("travel-planner", "REC-404", "workspace-123", "module-456"))
                .willThrow(new RuntimeApiException(
                        HttpStatus.NOT_FOUND,
                        "runtime_record_not_found",
                        "Runtime record not found."
                ));

        mockMvc.perform(get("/api/v1/internal/runtime/templates/travel-planner/records/REC-404")
                        .queryParam("workspaceId", "workspace-123")
                        .queryParam("moduleInstanceId", "module-456"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("runtime_record_not_found"))
                .andExpect(jsonPath("$.message").value("Runtime record not found."))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    void getRuntimeTimelineReturnsPublicSafeItems() throws Exception {
        given(genericRecordRuntimeService.getTimeline(
                "travel-planner",
                "REC-002",
                "workspace-123",
                "module-456"
        )).willReturn(List.of(
                new GenericRuntimeTimelineItemResponse(
                        "runtime_record_created",
                        OffsetDateTime.parse("2026-05-13T14:00:00Z"),
                        "user-789",
                        "Created runtime record",
                        Map.of()
                ),
                new GenericRuntimeTimelineItemResponse(
                        "runtime_status_changed",
                        OffsetDateTime.parse("2026-05-13T14:05:00Z"),
                        "user-789",
                        "Changed status: planned -> booked",
                        Map.of("previousStatus", "planned", "newStatus", "booked")
                )
        ));

        mockMvc.perform(get("/api/v1/internal/runtime/templates/travel-planner/records/REC-002/timeline")
                        .queryParam("workspaceId", "workspace-123")
                        .queryParam("moduleInstanceId", "module-456"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].type").value("runtime_record_created"))
                .andExpect(jsonPath("$.items[1].type").value("runtime_status_changed"))
                .andExpect(jsonPath("$.items[1].metadata.previousStatus").value("planned"))
                .andExpect(jsonPath("$.items[0].id").doesNotExist());

        verify(genericRecordRuntimeService)
                .getTimeline("travel-planner", "REC-002", "workspace-123", "module-456");
    }

    @Test
    void addRuntimeNoteReturnsTimelineItem() throws Exception {
        given(genericRecordRuntimeService.addNote(
                org.mockito.ArgumentMatchers.eq("travel-planner"),
                org.mockito.ArgumentMatchers.eq("REC-002"),
                org.mockito.ArgumentMatchers.any()
        )).willReturn(new GenericRuntimeTimelineItemResponse(
                "runtime_note_added",
                OffsetDateTime.parse("2026-05-13T14:10:00Z"),
                "user-789",
                "Added note: Flight booked for June.",
                Map.of("note", "Flight booked for June.")
        ));

        mockMvc.perform(post("/api/v1/internal/runtime/templates/travel-planner/records/REC-002/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "workspaceId": "workspace-123",
                                  "moduleInstanceId": "module-456",
                                  "actorId": "user-789",
                                  "note": "Flight booked for June."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("runtime_note_added"))
                .andExpect(jsonPath("$.message").value("Added note: Flight booked for June."))
                .andExpect(jsonPath("$.id").doesNotExist());

        verify(genericRecordRuntimeService)
                .addNote(
                        org.mockito.ArgumentMatchers.eq("travel-planner"),
                        org.mockito.ArgumentMatchers.eq("REC-002"),
                        org.mockito.ArgumentMatchers.any()
                );
    }

}
