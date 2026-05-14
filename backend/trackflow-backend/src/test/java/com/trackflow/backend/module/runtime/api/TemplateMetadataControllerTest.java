package com.trackflow.backend.module.runtime.api;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.backend.module.runtime.application.TemplateFieldMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadataService;
import com.trackflow.backend.module.runtime.application.TemplateSummary;
import com.trackflow.backend.module.runtime.application.TemplateStatusMetadata;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TemplateMetadataController.class)
class TemplateMetadataControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TemplateMetadataService templateMetadataService;

    @Test
    void listTemplatesReturnsPublicSafeActiveTemplateSummaries() throws Exception {
        given(templateMetadataService.listActiveTemplates())
                .willReturn(List.of(
                        new TemplateSummary(
                                "job-search",
                                1,
                                "Job Search",
                                "Track job applications through statuses, notes, and timeline events."
                        ),
                        new TemplateSummary(
                                "project-tracker",
                                1,
                                "Project Tracker",
                                "Track projects through planning, execution, review, and completion."
                        )
                ));

        mockMvc.perform(get("/api/v1/internal/templates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].templateId").value("job-search"))
                .andExpect(jsonPath("$[0].templateVersion").value(1))
                .andExpect(jsonPath("$[0].name").value("Job Search"))
                .andExpect(jsonPath("$[0].id").doesNotExist())
                .andExpect(jsonPath("$[1].templateId").value("project-tracker"))
                .andExpect(jsonPath("$[1].templateVersion").value(1))
                .andExpect(jsonPath("$[1].name").value("Project Tracker"))
                .andExpect(jsonPath("$[1].id").doesNotExist());
    }

    @Test
    void getTemplateReturnsSeededMetadata() throws Exception {
        given(templateMetadataService.getTemplate("job-search"))
                .willReturn(new TemplateMetadata(
                        "job-search",
                        1,
                        "Job Search",
                        "Track job applications through statuses, notes, and timeline events.",
                        List.of(new TemplateFieldMetadata("company", "Company", "text", true, List.of())),
                        List.of(new TemplateStatusMetadata("saved", "Saved"))
                ));

        mockMvc.perform(get("/api/v1/internal/templates/job-search"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templateId").value("job-search"))
                .andExpect(jsonPath("$.fields[0].key").value("company"))
                .andExpect(jsonPath("$.statuses[0].value").value("saved"));
    }

    @Test
    void getTemplateReturnsProjectTrackerMetadata() throws Exception {
        given(templateMetadataService.getTemplate("project-tracker"))
                .willReturn(new TemplateMetadata(
                                "project-tracker",
                                1,
                                "Project Tracker",
                                "Track projects through planning, execution, review, and completion.",
                                List.of(
                                new TemplateFieldMetadata("name", "Project Name", "text", true, List.of()),
                                new TemplateFieldMetadata("owner", "Owner", "text", false, List.of()),
                                new TemplateFieldMetadata("dueDate", "Due Date", "date", false, List.of()),
                                new TemplateFieldMetadata("notes", "Notes", "textarea", false, List.of())
                        ),
                        List.of(
                                new TemplateStatusMetadata("planned", "Planned"),
                                new TemplateStatusMetadata("in_progress", "In Progress"),
                                new TemplateStatusMetadata("blocked", "Blocked"),
                                new TemplateStatusMetadata("done", "Done")
                        )
                ));

        mockMvc.perform(get("/api/v1/internal/templates/project-tracker"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templateId").value("project-tracker"))
                .andExpect(jsonPath("$.fields[0].key").value("name"))
                .andExpect(jsonPath("$.statuses[0].value").value("planned"));
    }

    @Test
    void getTemplateReturnsSelectOptionsWhenPresent() throws Exception {
        given(templateMetadataService.getTemplate("travel-planner"))
                .willReturn(new TemplateMetadata(
                        "travel-planner",
                        1,
                        "Travel Planner",
                        "Plan trips with a select field.",
                        List.of(new TemplateFieldMetadata(
                                "phase",
                                "Phase",
                                "select",
                                true,
                                List.of(
                                        new com.trackflow.backend.module.runtime.application.TemplateFieldOptionMetadata("planning", "Planning"),
                                        new com.trackflow.backend.module.runtime.application.TemplateFieldOptionMetadata("booked", "Booked")
                                )
                        )),
                        List.of(new TemplateStatusMetadata("planning", "Planning"))
                ));

        mockMvc.perform(get("/api/v1/internal/templates/travel-planner"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fields[0].type").value("select"))
                .andExpect(jsonPath("$.fields[0].options[0].value").value("planning"))
                .andExpect(jsonPath("$.fields[0].options[0].label").value("Planning"));
    }
}
