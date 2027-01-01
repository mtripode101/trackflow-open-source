package com.trackflow.backend.module.runtime.application.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.trackflow.backend.module.runtime.api.ApplicationResponse;
import com.trackflow.backend.module.runtime.api.CreateApplicationRequest;
import com.trackflow.backend.module.runtime.api.RecordListItemResponse;
import com.trackflow.backend.module.runtime.application.ApplicationService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultApplicationFacadeTest {

    @Mock
    private ApplicationService applicationService;

    @Test
    void createApplicationDelegatesToService() {
        CreateApplicationRequest request = mock(CreateApplicationRequest.class);
        ApplicationResponse response = mock(ApplicationResponse.class);

        given(applicationService.createApplication(request)).willReturn(response);

        DefaultApplicationFacade facade = new DefaultApplicationFacade(applicationService);

        assertThat(facade.createApplication(request)).isSameAs(response);
        verify(applicationService).createApplication(request);
    }

    @Test
    void listApplicationsDelegatesToService() {
        RecordListItemResponse response = mock(RecordListItemResponse.class);
        List<RecordListItemResponse> expected = List.of(response);

        given(applicationService.listApplications("ws-001", "mod-001"))
                .willReturn(expected);

        DefaultApplicationFacade facade = new DefaultApplicationFacade(applicationService);

        assertThat(facade.listApplications("ws-001", "mod-001"))
                .isSameAs(expected);
        verify(applicationService).listApplications("ws-001", "mod-001");
    }
}
