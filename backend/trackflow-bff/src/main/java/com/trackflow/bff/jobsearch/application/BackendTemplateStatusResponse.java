package com.trackflow.bff.jobsearch.application;

/**
 * Mirrors one status from the backend internal template metadata API.
 */
public record BackendTemplateStatusResponse(String value, String label) {
}
