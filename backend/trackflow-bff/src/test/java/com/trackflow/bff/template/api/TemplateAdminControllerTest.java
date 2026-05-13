package com.trackflow.bff.template.api;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.bff.template.application.TemplateAdminBffService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TemplateAdminController.class)
@AutoConfigureMockMvc(addFilters = false)
class TemplateAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TemplateAdminBffService templateAdminBffService;

    @Test
    void createDraftReturnsDraftTemplateDetail() throws Exception {
        given(templateAdminBffService.createDraft(org.mockito.ArgumentMatchers.any()))
                .willReturn(new TemplateDraftResponse(
                        "reading-list",
                        1,
                        "draft",
                        "Reading List",
                        "Track books to read.",
                        "reading",
                        "planned",
                        List.of(),
                        List.of()
                ));

        mockMvc.perform(post("/api/v1/template-admin/templates/drafts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "templateId": "reading-list",
                                  "name": "Reading List",
                                  "description": "Track books to read.",
                                  "recordType": "reading",
                                  "initialStatus": "planned",
                                  "fields": [],
                                  "statuses": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templateId").value("reading-list"))
                .andExpect(jsonPath("$.lifecycleStatus").value("draft"));
    }

    @Test
    void getDraftReturnsDraftTemplateDetail() throws Exception {
        given(templateAdminBffService.getDraft("reading-list"))
                .willReturn(new TemplateDraftResponse(
                        "reading-list",
                        1,
                        "draft",
                        "Reading List",
                        "Track books to read.",
                        "reading",
                        "",
                        List.of(),
                        List.of()
                ));

        mockMvc.perform(get("/api/v1/template-admin/templates/reading-list/draft"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templateId").value("reading-list"));
    }

    @Test
    void updateDraftReturnsUpdatedTemplateDetail() throws Exception {
        given(templateAdminBffService.updateDraft(org.mockito.ArgumentMatchers.eq("reading-list"), org.mockito.ArgumentMatchers.any()))
                .willReturn(new TemplateDraftResponse(
                        "reading-list",
                        1,
                        "draft",
                        "Reading List Updated",
                        "Track books to read.",
                        "reading",
                        "planned",
                        List.of(),
                        List.of()
                ));

        mockMvc.perform(put("/api/v1/template-admin/templates/reading-list/draft")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "templateId": "reading-list",
                                  "name": "Reading List Updated",
                                  "description": "Track books to read.",
                                  "recordType": "reading",
                                  "initialStatus": "planned",
                                  "fields": [],
                                  "statuses": []
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Reading List Updated"));
    }

    @Test
    void publishDraftReturnsBadRequestWhenValidationFails() throws Exception {
        given(templateAdminBffService.publishDraft("reading-list"))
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

        mockMvc.perform(post("/api/v1/template-admin/templates/reading-list/publish"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validation.errors[0].code").value("missing_fields"));
    }
}
