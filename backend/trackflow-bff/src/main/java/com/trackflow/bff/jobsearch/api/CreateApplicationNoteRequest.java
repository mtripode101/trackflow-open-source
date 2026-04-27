package com.trackflow.bff.jobsearch.api;

import jakarta.validation.constraints.NotBlank;

/**
 * Defines the BFF request used to add a note to an application.
 *
 * @param text the note text
 */
public record CreateApplicationNoteRequest(@NotBlank String text) {
}
