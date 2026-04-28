package com.trackflow.backend.module.runtime.api;

import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.backend.module.runtime.application.RecordNoteService;
import com.trackflow.backend.module.runtime.application.RecordQueryService;
import com.trackflow.backend.module.runtime.application.RecordStatusService;
import com.trackflow.backend.module.runtime.application.RecordTimelineService;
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

@WebMvcTest(RecordRuntimeController.class)
class RecordRuntimeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RecordStatusService recordStatusService;

    @MockBean
    private RecordNoteService recordNoteService;

    @MockBean
    private RecordTimelineService recordTimelineService;

    @MockBean
    private RecordQueryService recordQueryService;

    @Test
    void listRecordsReturnsGenericRuntimeList() throws Exception {
        given(recordQueryService.listRecords("ws-001", "mod-001", "application"))
                .willReturn(List.of(new RecordListItemResponse(
                        "app-001",
                        "APP-001",
                        "Backend Engineer @ Acme",
                        "application",
                        "saved",
                        OffsetDateTime.parse("2026-04-27T13:00:19Z"),
                        OffsetDateTime.parse("2026-04-27T13:05:00Z"),
                        Map.of("company", "Acme")
                )));

        mockMvc.perform(get("/api/v1/internal/records")
                        .param("workspaceId", "ws-001")
                        .param("moduleInstanceId", "mod-001")
                        .param("recordType", "application"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].recordId").value("app-001"))
                .andExpect(jsonPath("$[0].fields.company").value("Acme"));

        verify(recordQueryService).listRecords("ws-001", "mod-001", "application");
    }

    @Test
    void changeStatusReturnsCreatedResponse() throws Exception {
        given(recordStatusService.changeStatus(org.mockito.ArgumentMatchers.eq("app-001"), org.mockito.ArgumentMatchers.any()))
                .willReturn(new RecordStatusResponse(
                        "app-001",
                        "application",
                        "saved",
                        "applied",
                        OffsetDateTime.parse("2026-04-27T14:00:00Z")
                ));

        mockMvc.perform(post("/api/v1/internal/records/app-001/status-changes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "workspaceId": "ws-001",
                                  "moduleInstanceId": "mod-001",
                                  "targetStatus": "applied",
                                  "actorId": "user-001",
                                  "correlationId": "corr-001"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentStatus").value("applied"));
    }

    @Test
    void addNoteReturnsCreatedResponse() throws Exception {
        given(recordNoteService.addNote(org.mockito.ArgumentMatchers.eq("app-001"), org.mockito.ArgumentMatchers.any()))
                .willReturn(new NoteResponse(
                        "note-001",
                        "app-001",
                        "application",
                        "Follow up tomorrow.",
                        OffsetDateTime.parse("2026-04-27T15:00:00Z")
                ));

        mockMvc.perform(post("/api/v1/internal/records/app-001/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "workspaceId": "ws-001",
                                  "moduleInstanceId": "mod-001",
                                  "text": "Follow up tomorrow.",
                                  "actorId": "user-001",
                                  "correlationId": "corr-001"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.noteId").value("note-001"));
    }

    @Test
    void getTimelineReturnsMergedEntries() throws Exception {
        given(recordTimelineService.getTimeline("app-001", "ws-001", "mod-001"))
                .willReturn(List.of(new TimelineEntryResponse(
                        "evt-001",
                        "application.created",
                        "event",
                        OffsetDateTime.parse("2026-04-27T13:00:19Z"),
                        "Application created",
                        "Created Backend Engineer @ Acme."
                )));

        mockMvc.perform(get("/api/v1/internal/records/app-001/timeline")
                        .param("workspaceId", "ws-001")
                        .param("moduleInstanceId", "mod-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].entryType").value("application.created"));
    }
}
