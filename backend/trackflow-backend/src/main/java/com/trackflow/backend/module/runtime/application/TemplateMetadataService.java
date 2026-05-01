package com.trackflow.backend.module.runtime.application;

/**
 * Keeps template lookup behind a service so the current in-memory seed can later
 * be replaced by database-backed templates without changing controllers.
 */
public interface TemplateMetadataService {

    TemplateMetadata getTemplate(String templateId);
}
