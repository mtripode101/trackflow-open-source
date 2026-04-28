package com.trackflow.bff.api;

/**
 * Represents one field-level validation problem returned by the BFF.
 *
 * @param field the invalid field name
 * @param message the validation message for that field
 */
public record ApiFieldErrorResponse(String field, String message) {
}
