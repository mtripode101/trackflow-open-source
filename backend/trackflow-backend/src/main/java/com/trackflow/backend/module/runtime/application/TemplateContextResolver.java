package com.trackflow.backend.module.runtime.application;

/**
 * Resolves the template context used by the runtime layer.
 *
 * <p>This keeps template identity decisions out of record-specific services while the MVP
 * still runs with one default template context.</p>
 */
public interface TemplateContextResolver {

    /**
     * Resolves the seeded template context for the current runtime request.
     *
     * @param workspaceId the workspace identifier
     * @param moduleInstanceId the module instance identifier
     * @param recordType the runtime record type
     * @return the resolved runtime context
     */
    TemplateRuntimeContext resolveRuntimeContext(String workspaceId, String moduleInstanceId, String recordType);
}
