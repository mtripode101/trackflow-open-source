package com.trackflow.backend.module.runtime.application.impl;

import com.trackflow.backend.module.runtime.application.TemplateFieldMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadata;
import com.trackflow.backend.module.runtime.application.TemplateMetadataService;
import com.trackflow.backend.module.runtime.application.TemplateStatusMetadata;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Keeps the Job Search template definition in one place for the MVP.
 * Later this can be replaced by Flyway-seeded or user-defined templates.
 */
@Service
public class TemplateMetadataServiceImpl implements TemplateMetadataService {

    private static final String JOB_SEARCH_TEMPLATE_ID = "job-search";
    private static final int JOB_SEARCH_TEMPLATE_VERSION = 1;

    private final Map<String, TemplateMetadata> templates = Map.of(
            JOB_SEARCH_TEMPLATE_ID,
            new TemplateMetadata(
                    JOB_SEARCH_TEMPLATE_ID,
                    JOB_SEARCH_TEMPLATE_VERSION,
                    "Job Search",
                    "Track job applications through statuses, notes, and timeline events.",
                    List.of(
                            new TemplateFieldMetadata("company", "Company", "text", true),
                            new TemplateFieldMetadata("role", "Role", "text", true),
                            new TemplateFieldMetadata("jobLink", "Job Link", "url", false),
                            new TemplateFieldMetadata("notes", "Initial Notes", "textarea", false)
                    ),
                    List.of(
                            new TemplateStatusMetadata("saved", "Saved"),
                            new TemplateStatusMetadata("applied", "Applied"),
                            new TemplateStatusMetadata("interview", "Interview"),
                            new TemplateStatusMetadata("offer", "Offer"),
                            new TemplateStatusMetadata("rejected", "Rejected")
                    )
            )
    );

    @Override
    public TemplateMetadata getTemplate(String templateId) {
        TemplateMetadata template = templates.get(templateId);

        if (template == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found: " + templateId);
        }

        return template;
    }
}
