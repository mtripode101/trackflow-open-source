package com.trackflow.bff.runtime.api;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import com.trackflow.bff.api.ApiFieldErrorResponse;
import com.trackflow.bff.runtime.application.RuntimeApiException;
import com.trackflow.bff.runtime.application.RuntimeTemplateBffService;
import java.time.OffsetDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RuntimeTemplateController.class)
@AutoConfigureMockMvc(addFilters = false)
class RuntimeTemplateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RuntimeTemplateBffService runtimeTemplateBffService;

    @Test
    void getRecordReturnsPublicSafeRuntimeResponse() throws Exception {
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
                        Map.of("name", "Trip to Japan", "owner", "Martin")
                ));

        mockMvc.perform(get("/api/v1/runtime/templates/travel-planner/records/REC-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicId").value("REC-123"))
                .andExpect(jsonPath("$.templateId").value("travel-planner"))
                .andExpect(jsonPath("$.fieldValues.owner").value("Martin"))
                .andExpect(jsonPath("$.recordId").doesNotExist());
    }

    @Test
    void listRecordsReturnsPublicSafeRuntimeResponse() throws Exception {
        given(runtimeTemplateBffService.listRecords("travel-planner"))
                .willReturn(new RuntimeRecordListResponse(List.of(
                        new RuntimeRecordResponse(
                                "REC-123",
                                "travel-planner",
                                1,
                                "travel-plan",
                                "planned",
                                "user-789",
                                "user-789",
                                OffsetDateTime.parse("2026-05-13T10:15:30Z"),
                                Map.of("name", "Trip to Japan", "owner", "Martin")
                        )
                )));

        mockMvc.perform(get("/api/v1/runtime/templates/travel-planner/records"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.records[0].publicId").value("REC-123"))
                .andExpect(jsonPath("$.records[0].templateId").value("travel-planner"))
                .andExpect(jsonPath("$.records[0].fieldValues.name").value("Trip to Japan"))
                .andExpect(jsonPath("$.records[0].recordId").doesNotExist());
    }

    @Test
    void createRecordReturnsPublicSafeRuntimeResponse() throws Exception {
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
                        Map.of("name", "Trip to Japan", "owner", "Martin")
                ));

        mockMvc.perform(post("/api/v1/runtime/templates/travel-planner/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fieldValues": {
                                    "name": "Trip to Japan",
                                    "owner": "Martin"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publicId").value("REC-123"))
                .andExpect(jsonPath("$.templateId").value("travel-planner"))
                .andExpect(jsonPath("$.templateVersion").value(1))
                .andExpect(jsonPath("$.recordType").value("travel-plan"))
                .andExpect(jsonPath("$.status").value("planned"))
                .andExpect(jsonPath("$.fieldValues.name").value("Trip to Japan"))
                .andExpect(jsonPath("$.recordId").doesNotExist());
    }
    @Test
    void createRecordValidationErrorReturnsFieldErrors() throws Exception {
        given(runtimeTemplateBffService.createRecord(org.mockito.ArgumentMatchers.eq("travel-planner"), org.mockito.ArgumentMatchers.any()))
                .willThrow(new RuntimeApiException(
                        HttpStatus.BAD_REQUEST,
                        "runtime_required_field_missing",
                        "Runtime record is missing required fields.",
                        List.of(new ApiFieldErrorResponse("destination", "Destination is required."))
                ));

        mockMvc.perform(post("/api/v1/runtime/templates/travel-planner/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fieldValues": {}
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("runtime_required_field_missing"))
                .andExpect(jsonPath("$.message").value("Runtime record is missing required fields."))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("destination"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Destination is required."));
    }

    @Test
    void changeStatusReturnsPublicSafeRuntimeResponse() throws Exception {
        given(runtimeTemplateBffService.changeStatus(
                org.mockito.ArgumentMatchers.eq("travel-planner"),
                org.mockito.ArgumentMatchers.eq("REC-123"),
                org.mockito.ArgumentMatchers.any()
        )).willReturn(new RuntimeRecordResponse(
                "REC-123",
                "travel-planner",
                1,
                "travel-plan",
                "booked",
                "user-789",
                "user-789",
                OffsetDateTime.parse("2026-05-13T10:15:30Z"),
                Map.of("name", "Trip to Japan")
        ));

        mockMvc.perform(post("/api/v1/runtime/templates/travel-planner/records/REC-123/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "booked"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicId").value("REC-123"))
                .andExpect(jsonPath("$.status").value("booked"))
                .andExpect(jsonPath("$.recordId").doesNotExist());
    }

    @Test
    void updateRecordReturnsPublicSafeRuntimeResponse() throws Exception {
        given(runtimeTemplateBffService.updateRecord(
                org.mockito.ArgumentMatchers.eq("travel-planner"),
                org.mockito.ArgumentMatchers.eq("REC-123"),
                org.mockito.ArgumentMatchers.any()
        )).willReturn(new RuntimeRecordResponse(
                "REC-123",
                "travel-planner",
                1,
                "travel-plan",
                "booked",
                "user-789",
                "user-789",
                OffsetDateTime.parse("2026-05-13T10:15:30Z"),
                Map.of("name", "Trip to Mendoza")
        ));

        mockMvc.perform(put("/api/v1/runtime/templates/travel-planner/records/REC-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fieldValues": {
                                    "name": "Trip to Mendoza"
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicId").value("REC-123"))
                .andExpect(jsonPath("$.status").value("booked"))
                .andExpect(jsonPath("$.fieldValues.name").value("Trip to Mendoza"))
                .andExpect(jsonPath("$.recordId").doesNotExist());
    }

    @Test
    void getTimelineReturnsPublicSafeRuntimeItems() throws Exception {
        given(runtimeTemplateBffService.getTimeline("travel-planner", "REC-123"))
                .willReturn(new RuntimeTimelineResponse(List.of(
                        new RuntimeTimelineItemResponse(
                                "runtime_record_created",
                                OffsetDateTime.parse("2026-05-13T10:15:30Z"),
                                "user-001",
                                "Created runtime record",
                                Map.of()
                        ),
                        new RuntimeTimelineItemResponse(
                                "runtime_note_added",
                                OffsetDateTime.parse("2026-05-13T10:25:30Z"),
                                "user-001",
                                "Added note: Flight booked for June.",
                                Map.of("note", "Flight booked for June.")
                        )
                )));

        mockMvc.perform(get("/api/v1/runtime/templates/travel-planner/records/REC-123/timeline"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].type").value("runtime_record_created"))
                .andExpect(jsonPath("$.items[1].type").value("runtime_note_added"))
                .andExpect(jsonPath("$.items[0].id").doesNotExist());
    }

    @Test
    void addNoteReturnsRuntimeTimelineItem() throws Exception {
        given(runtimeTemplateBffService.addNote(
                org.mockito.ArgumentMatchers.eq("travel-planner"),
                org.mockito.ArgumentMatchers.eq("REC-123"),
                org.mockito.ArgumentMatchers.any()
        )).willReturn(new RuntimeTimelineItemResponse(
                "runtime_note_added",
                OffsetDateTime.parse("2026-05-13T10:25:30Z"),
                "user-001",
                "Added note: Flight booked for June.",
                Map.of("note", "Flight booked for June.")
        ));

        mockMvc.perform(post("/api/v1/runtime/templates/travel-planner/records/REC-123/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "note": "Flight booked for June."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("runtime_note_added"))
                .andExpect(jsonPath("$.message").value("Added note: Flight booked for June."))
                .andExpect(jsonPath("$.id").doesNotExist());
    }

}
