package com.trackflow.bff.jobsearch.application;

import com.trackflow.bff.jobsearch.api.JobSearchStatusOptionResponse;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Keeps the MVP Job Search status vocabulary at the BFF edge.
 * This avoids leaking product-specific status semantics into the generic backend runtime.
 */
@Component
public class JobSearchStatusCatalog {

    private static final List<JobSearchStatusOptionResponse> STATUS_OPTIONS = List.of(
            new JobSearchStatusOptionResponse("saved", "Saved"),
            new JobSearchStatusOptionResponse("applied", "Applied"),
            new JobSearchStatusOptionResponse("interview", "Interview"),
            new JobSearchStatusOptionResponse("offer", "Offer"),
            new JobSearchStatusOptionResponse("rejected", "Rejected")
    );

    public List<JobSearchStatusOptionResponse> listOptions() {
        return STATUS_OPTIONS;
    }

    public boolean supports(String status) {
        return STATUS_OPTIONS.stream().anyMatch(option -> option.value().equals(status));
    }
}
