package com.trackflow.bff.jobsearch.application;

import org.springframework.stereotype.Component;

/**
 * Keeps the seeded Job Search template identity centralized after runtime scoping becomes user-specific.
 */
@Component
public class JobSearchTemplateContext {

    private static final String RECORD_TYPE = "application";
    private static final String TEMPLATE_ID = "job-search";
    private static final int TEMPLATE_VERSION = 1;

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
