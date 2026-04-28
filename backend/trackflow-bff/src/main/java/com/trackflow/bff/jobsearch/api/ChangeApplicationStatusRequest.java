package com.trackflow.bff.jobsearch.api;

import jakarta.validation.constraints.NotBlank;

/**
 * Defines the BFF request used to change an application status.
 *
 * @param targetStatus the requested new status
 */
public record ChangeApplicationStatusRequest(@NotBlank String targetStatus) {
}
