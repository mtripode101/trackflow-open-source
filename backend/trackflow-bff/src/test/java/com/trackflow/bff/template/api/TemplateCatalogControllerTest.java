package com.trackflow.bff.template.api;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.bff.template.application.TemplateCatalogBffService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TemplateCatalogController.class)
@AutoConfigureMockMvc(addFilters = false)
class TemplateCatalogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TemplateCatalogBffService templateCatalogBffService;

    @Test
    void listTemplatesReturnsActiveTemplateSummaries() throws Exception {
        given(templateCatalogBffService.listTemplates())
                .willReturn(List.of(
                        new TemplateSummaryResponse(
                                "job-search",
                                1,
                                "Job Search",
                                "Track job applications through statuses, notes, and timeline events."
                        ),
                        new TemplateSummaryResponse(
                                "project-tracker",
                                1,
                                "Project Tracker",
                                "Track projects through planning, execution, review, and completion."
                        )
                ));

        mockMvc.perform(get("/api/v1/templates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].templateId").value("job-search"))
                .andExpect(jsonPath("$[0].templateVersion").value(1))
                .andExpect(jsonPath("$[0].name").value("Job Search"))
                .andExpect(jsonPath("$[1].templateId").value("project-tracker"))
                .andExpect(jsonPath("$[1].templateVersion").value(1))
                .andExpect(jsonPath("$[1].name").value("Project Tracker"))
                .andExpect(jsonPath("$[1].id").doesNotExist());
    }
}
