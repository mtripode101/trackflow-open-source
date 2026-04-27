package com.trackflow.bff.jobsearch.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.trackflow.bff.jobsearch.api.ApplicationResponse;
import com.trackflow.bff.jobsearch.api.CreateApplicationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class JobSearchBffServiceTest {

    private MockRestServiceServer server;

    private JobSearchBffService jobSearchBffService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        jobSearchBffService = new JobSearchBffService(builder, "http://localhost:8096");
    }

    @Test
    void createApplicationForwardsRequestWithFixedMvpContext() throws Exception {
        server.expect(requestTo("http://localhost:8096/internal/job-search/applications"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().string(allOf(
                        containsString("\"workspaceId\":\"00000000-0000-0000-0000-000000000001\""),
                        containsString("\"moduleInstanceId\":\"00000000-0000-0000-0000-000000000101\""),
                        containsString("\"actorId\":\"00000000-0000-0000-0000-000000000999\""),
                        containsString("\"company\":\"Acme\""),
                        containsString("\"role\":\"Backend Engineer\""),
                        containsString("\"jobLink\":\"https://example.com/job\""),
                        containsString("\"notes\":\"Apply this week\""),
                        containsString("\"correlationId\":\"")
                )))
                .andRespond(withSuccess("""
                        {
                          "applicationId": "app-001",
                          "publicId": "APP-001",
                          "title": "Backend Engineer @ Acme",
                          "company": "Acme",
                          "role": "Backend Engineer",
                          "status": "saved",
                          "createdAt": "2026-04-27T13:00:19Z"
                        }
                        """, MediaType.APPLICATION_JSON));

        ApplicationResponse response = jobSearchBffService.createApplication(new CreateApplicationRequest(
                "Acme",
                "Backend Engineer",
                "https://example.com/job",
                "Apply this week"
        ));

        assertThat(response.applicationId()).isEqualTo("app-001");
        assertThat(response.publicId()).isEqualTo("APP-001");
        assertThat(response.company()).isEqualTo("Acme");
        assertThat(response.status()).isEqualTo("saved");
        server.verify();
    }
}
