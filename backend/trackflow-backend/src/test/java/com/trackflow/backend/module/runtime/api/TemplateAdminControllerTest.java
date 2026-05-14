package com.trackflow.backend.module.runtime.api;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.backend.module.runtime.application.TemplateDraftService;
import com.trackflow.backend.module.runtime.application.TemplatePublicationService;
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

    @MockBean
    private TemplatePublicationService templatePublicationService;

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
                        List.of(new TemplateDraftFieldResponse("title", "Title", "text", true, 1, List.of())),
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

    @Test
    void validateDraftReturnsStructuredValidationResult() throws Exception {
        given(templatePublicationService.validateDraftForPublication("reading-list"))
                .willReturn(new TemplateValidationResultResponse(
                        false,
                        List.of(new TemplateValidationErrorResponse(
                                "missing_statuses",
                                "statuses",
                                "At least one status is required."
                        ))
                ));

        mockMvc.perform(post("/api/v1/internal/template-admin/templates/reading-list/validate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.errors[0].code").value("missing_statuses"))
                .andExpect(jsonPath("$.errors[0].field").value("statuses"));
    }

    @Test
    void updateDraftReturnsUpdatedDraftTemplateDetail() throws Exception {
        given(templateDraftService.updateDraft(org.mockito.ArgumentMatchers.eq("reading-list"), org.mockito.ArgumentMatchers.any()))
                .willReturn(new TemplateDraftResponse(
                        "reading-list",
                        1,
                        "draft",
                        "Reading List Updated",
                        "Keep track of books to read.",
                        "reading",
                        "planned",
                        List.of(new TemplateDraftFieldResponse("title", "Title", "text", true, 1, List.of())),
                        List.of(new TemplateDraftStatusResponse("planned", "Planned", 1))
                ));

        mockMvc.perform(put("/api/v1/internal/template-admin/templates/reading-list/draft")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "templateId": "reading-list",
                                  "name": "Reading List Updated",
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
                .andExpect(jsonPath("$.name").value("Reading List Updated"))
                .andExpect(jsonPath("$.lifecycleStatus").value("draft"));
    }

    @Test
    void publishDraftReturnsBadRequestWhenValidationFails() throws Exception {
        given(templatePublicationService.publishDraft("reading-list"))
                .willReturn(new TemplatePublicationResponse(
                        false,
                        new TemplateValidationResultResponse(
                                false,
                                List.of(new TemplateValidationErrorResponse(
                                        "missing_fields",
                                        "fields",
                                        "At least one field is required."
                                ))
                        ),
                        null
                ));

        mockMvc.perform(post("/api/v1/internal/template-admin/templates/reading-list/publish"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.published").value(false))
                .andExpect(jsonPath("$.validation.valid").value(false))
                .andExpect(jsonPath("$.validation.errors[0].code").value("missing_fields"));
    }

    @Test
    void publishDraftReturnsPublishedTemplateOnSuccess() throws Exception {
        given(templatePublicationService.publishDraft("reading-list"))
                .willReturn(new TemplatePublicationResponse(
                        true,
                        new TemplateValidationResultResponse(true, List.of()),
                        new TemplateDraftResponse(
                                "reading-list",
                                1,
                                "active",
                                "Reading List",
                                "Keep track of books to read.",
                                "reading",
                                "planned",
                                List.of(new TemplateDraftFieldResponse("title", "Title", "text", true, 1, List.of())),
                                List.of(new TemplateDraftStatusResponse("planned", "Planned", 1))
                        )
                ));

        mockMvc.perform(post("/api/v1/internal/template-admin/templates/reading-list/publish"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true))
                .andExpect(jsonPath("$.validation.valid").value(true))
                .andExpect(jsonPath("$.template.lifecycleStatus").value("active"))
                .andExpect(jsonPath("$.template.templateId").value("reading-list"));
    }
}
