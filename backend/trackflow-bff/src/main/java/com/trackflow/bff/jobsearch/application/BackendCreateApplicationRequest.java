package com.trackflow.bff.jobsearch.application;

/**
 * Defines the backend request forwarded by the BFF.
 *
 * @param workspaceId the workspace identifier
 * @param moduleInstanceId the module instance identifier
 * @param company the company name
 * @param role the role title
 * @param jobLink the optional job link
 * @param notes the optional notes
 * @param actorId the resolved actor id
 * @param correlationId the correlation identifier
 */
public record BackendCreateApplicationRequest(
        String workspaceId,
        String moduleInstanceId,
        String company,
        String role,
        String jobLink,
        String notes,
        String actorId,
        String correlationId
) {
}
