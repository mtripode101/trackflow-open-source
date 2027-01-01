package com.trackflow.backend.module.runtime.application.facade;

import com.trackflow.backend.module.runtime.api.ApplicationResponse;
import com.trackflow.backend.module.runtime.api.CreateApplicationRequest;
import com.trackflow.backend.module.runtime.api.RecordListItemResponse;
import com.trackflow.backend.module.runtime.application.ApplicationService;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Default facade for Job Search application operations.
 */
@Service
public class DefaultApplicationFacade implements ApplicationFacade {

    private final ApplicationService applicationService;

    public DefaultApplicationFacade(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @Override
    public ApplicationResponse createApplication(CreateApplicationRequest request) {
        return applicationService.createApplication(request);
    }

    @Override
    public List<RecordListItemResponse> listApplications(String workspaceId, String moduleInstanceId) {
        return applicationService.listApplications(workspaceId, moduleInstanceId);
    }
}
