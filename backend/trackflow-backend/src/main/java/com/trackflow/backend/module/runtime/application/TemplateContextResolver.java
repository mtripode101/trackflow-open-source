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

    /**
     * Resolves the template context for one explicit template identifier while keeping
     * the existing default path available for current callers.
     *
     * @param workspaceId the workspace identifier
     * @param moduleInstanceId the module instance identifier
     * @param recordType the runtime record type
     * @param templateId the requested public template id
     * @return the resolved runtime context
     */
    default TemplateRuntimeContext resolveRuntimeContext(
            String workspaceId,
            String moduleInstanceId,
            String recordType,
            String templateId
    ) {
        return resolveRuntimeContext(workspaceId, moduleInstanceId, recordType);
    }
}
