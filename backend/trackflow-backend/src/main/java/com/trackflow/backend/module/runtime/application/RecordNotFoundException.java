package com.trackflow.backend.module.runtime.application;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Raised when a runtime record cannot be found within the provided runtime context.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class RecordNotFoundException extends RuntimeException {

    public RecordNotFoundException() {
        super("Record not found for the provided runtime context.");
    }
}
