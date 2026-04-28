package com.trackflow.bff.jobsearch.api;

/**
 * Represents one allowed Job Search status option exposed to the frontend.
 *
 * @param value the stable machine-friendly value stored in runtime status history
 * @param label the readable label shown in the UI
 */
public record JobSearchStatusOptionResponse(String value, String label) {
}
