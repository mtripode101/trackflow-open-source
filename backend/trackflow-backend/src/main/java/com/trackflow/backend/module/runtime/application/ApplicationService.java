package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.api.ApplicationResponse;
import com.trackflow.backend.module.runtime.api.CreateApplicationRequest;
import com.trackflow.backend.module.runtime.api.RecordListItemResponse;
import java.util.List;

/**
 * Handles the Job Search application use cases exposed by the backend edge.
 */
public interface ApplicationService {

    ApplicationResponse createApplication(CreateApplicationRequest request);

    List<RecordListItemResponse> listApplications(String workspaceId, String moduleInstanceId);
}
