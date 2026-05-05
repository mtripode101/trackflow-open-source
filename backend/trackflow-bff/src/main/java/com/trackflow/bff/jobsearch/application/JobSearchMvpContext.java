package com.trackflow.bff.jobsearch.application;

import org.springframework.stereotype.Component;

/**
 * Provides the fixed MVP runtime context resolved by the BFF.
 */
@Component
public class JobSearchMvpContext {

    private static final String WORKSPACE_ID = "00000000-0000-0000-0000-000000000001";
    private static final String MODULE_INSTANCE_ID = "00000000-0000-0000-0000-000000000101";
    private static final String ACTOR_ID = "00000000-0000-0000-0000-000000000999";
    private static final String RECORD_TYPE = "application";
    private static final String TEMPLATE_ID = "job-search";
    private static final int TEMPLATE_VERSION = 1;

    public String workspaceId() {
        return WORKSPACE_ID;
    }

    public String moduleInstanceId() {
        return MODULE_INSTANCE_ID;
    }

    public String actorId() {
        return ACTOR_ID;
    }

    public String recordType() {
        return RECORD_TYPE;
    }

    public String templateId() {
        return TEMPLATE_ID;
    }

    public int templateVersion() {
        return TEMPLATE_VERSION;
    }
}
