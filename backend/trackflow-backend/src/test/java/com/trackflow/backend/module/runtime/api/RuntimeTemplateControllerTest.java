package com.trackflow.backend.module.runtime.api;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.backend.module.runtime.application.GenericRecordRuntimeService;
import java.time.OffsetDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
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
        given(genericRecordRuntimeService.getRecord("travel-planner", "REC-002"))
                .willReturn(new GenericRuntimeRecordSummaryResponse(
                        "REC-002",
                        "travel-planner",
                        1,
                        "travel-plan",
                        "booked",
                        OffsetDateTime.parse("2026-05-13T14:00:00Z"),
                        Map.of("name", "Trip to Japan", "owner", "Martin")
                ));

        mockMvc.perform(get("/api/v1/internal/runtime/templates/travel-planner/records/REC-002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicId").value("REC-002"))
                .andExpect(jsonPath("$.templateId").value("travel-planner"))
                .andExpect(jsonPath("$.status").value("booked"))
                .andExpect(jsonPath("$.fieldValues.name").value("Trip to Japan"))
                .andExpect(jsonPath("$.recordId").doesNotExist());

        verify(genericRecordRuntimeService).getRecord("travel-planner", "REC-002");
    }

    @Test
    void listRuntimeRecordsReturnsPublicSafeResponse() throws Exception {
        given(genericRecordRuntimeService.listRecords("travel-planner"))
                .willReturn(java.util.List.of(
                        new GenericRuntimeRecordSummaryResponse(
                                "REC-002",
                                "travel-planner",
                                1,
                                "travel-plan",
                                "booked",
                                OffsetDateTime.parse("2026-05-13T14:00:00Z"),
                                Map.of("name", "Trip to Japan")
                        )
                ));

        mockMvc.perform(get("/api/v1/internal/runtime/templates/travel-planner/records"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.records[0].publicId").value("REC-002"))
                .andExpect(jsonPath("$.records[0].templateId").value("travel-planner"))
                .andExpect(jsonPath("$.records[0].status").value("booked"))
                .andExpect(jsonPath("$.records[0].fieldValues.name").value("Trip to Japan"))
                .andExpect(jsonPath("$.records[0].recordId").doesNotExist());

        verify(genericRecordRuntimeService).listRecords("travel-planner");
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
                        OffsetDateTime.parse("2026-05-13T13:00:00Z"),
                        Map.of("name", "Trip to Japan")
                ));

        mockMvc.perform(post("/api/v1/internal/runtime/templates/travel-planner/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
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
}
