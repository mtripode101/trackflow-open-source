package com.trackflow.backend.module.runtime.api;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.backend.module.runtime.application.TemplateDraftService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TemplateAdminController.class)
class TemplateAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TemplateDraftService templateDraftService;

    @Test
    void createDraftReturnsDraftTemplateDetail() throws Exception {
        given(templateDraftService.createDraft(org.mockito.ArgumentMatchers.any()))
                .willReturn(new TemplateDraftResponse(
                        "reading-list",
                        1,
                        "draft",
                        "Reading List",
                        "Keep track of books to read.",
                        "reading",
                        "planned",
                        List.of(new TemplateDraftFieldResponse("title", "Title", "text", true, 1)),
                        List.of(new TemplateDraftStatusResponse("planned", "Planned", 1))
                ));

        mockMvc.perform(post("/api/v1/internal/template-admin/templates/drafts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "templateId": "reading-list",
                                  "name": "Reading List",
                                  "description": "Keep track of books to read.",
                                  "recordType": "reading",
                                  "initialStatus": "planned",
                                  "fields": [
                                    {
                                      "fieldKey": "title",
                                      "label": "Title",
                                      "fieldType": "text",
                                      "required": true,
                                      "displayOrder": 1
                                    }
                                  ],
                                  "statuses": [
                                    {
                                      "statusValue": "planned",
                                      "label": "Planned",
                                      "displayOrder": 1
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templateId").value("reading-list"))
                .andExpect(jsonPath("$.lifecycleStatus").value("draft"))
                .andExpect(jsonPath("$.fields[0].fieldKey").value("title"))
                .andExpect(jsonPath("$.id").doesNotExist());
    }

    @Test
    void getDraftReturnsDraftTemplateDetail() throws Exception {
        given(templateDraftService.getDraft("reading-list"))
                .willReturn(new TemplateDraftResponse(
                        "reading-list",
                        1,
                        "draft",
                        "Reading List",
                        "Keep track of books to read.",
                        "reading",
                        "",
                        List.of(),
                        List.of()
                ));

        mockMvc.perform(get("/api/v1/internal/template-admin/templates/reading-list/draft"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templateId").value("reading-list"))
                .andExpect(jsonPath("$.lifecycleStatus").value("draft"))
                .andExpect(jsonPath("$.templateVersion").value(1))
                .andExpect(jsonPath("$.id").doesNotExist());
    }
}
