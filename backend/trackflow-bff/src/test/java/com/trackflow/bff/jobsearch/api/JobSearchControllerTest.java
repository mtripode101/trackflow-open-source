package com.trackflow.bff.jobsearch.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trackflow.bff.jobsearch.application.JobSearchBffService;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;

@WebMvcTest(JobSearchController.class)
class JobSearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JobSearchBffService jobSearchBffService;

    @Test
    void createApplicationReturnsCreatedResponse() throws Exception {
        given(jobSearchBffService.createApplication(org.mockito.ArgumentMatchers.any()))
                .willReturn(new ApplicationResponse(
                        "app-001",
                        "APP-001",
                        "Backend Engineer @ Acme",
                        "Acme",
                        "Backend Engineer",
                        "saved",
                        OffsetDateTime.parse("2026-04-27T13:00:19Z")
                ));

        mockMvc.perform(post("/api/v1/job-search/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "company": "Acme",
                                  "role": "Backend Engineer",
                                  "jobLink": "https://example.com/job",
                                  "notes": "Apply this week"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.applicationId").value("app-001"))
                .andExpect(jsonPath("$.publicId").value("APP-001"))
                .andExpect(jsonPath("$.status").value("saved"));

        verify(jobSearchBffService).createApplication(org.mockito.ArgumentMatchers.any(CreateApplicationRequest.class));
    }

    @Test
    void createApplicationReturnsBadRequestWhenBodyIsInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/job-search/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "Backend Engineer"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(jobSearchBffService);
    }
}
