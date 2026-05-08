package com.trackflow.bff.jobsearch.application;

/**
 * Represents the authenticated runtime scope that one user should use for one job-search request.
 */
public record AuthenticatedRuntimeContext(
        String actorId,
        String workspaceId,
        String moduleInstanceId,
        String templateId
) {
}
