package com.trackflow.backend.module.runtime.application.facade;

import com.trackflow.backend.module.runtime.api.ApplicationResponse;
import com.trackflow.backend.module.runtime.api.CreateApplicationRequest;
import com.trackflow.backend.module.runtime.api.RecordListItemResponse;
import java.util.List;

/**
 * Application boundary for Job Search runtime operations.
 */
public interface ApplicationFacade {

    ApplicationResponse createApplication(CreateApplicationRequest request);

    List<RecordListItemResponse> listApplications(String workspaceId, String moduleInstanceId);
}
