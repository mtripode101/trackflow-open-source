package com.trackflow.backend.module.runtime.api;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.backend.module.runtime.application.TemplateFieldMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadataService;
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
    void getTemplateReturnsSeededMetadata() throws Exception {
        given(templateMetadataService.getTemplate("job-search"))
                .willReturn(new TemplateMetadata(
                        "job-search",
                        1,
                        "Job Search",
                        "Track job applications through statuses, notes, and timeline events.",
                        List.of(new TemplateFieldMetadata("company", "Company", "text", true)),
                        List.of(new TemplateStatusMetadata("saved", "Saved"))
                ));

        mockMvc.perform(get("/api/v1/internal/templates/job-search"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.templateId").value("job-search"))
                .andExpect(jsonPath("$.fields[0].key").value("company"))
                .andExpect(jsonPath("$.statuses[0].value").value("saved"));
    }
}
