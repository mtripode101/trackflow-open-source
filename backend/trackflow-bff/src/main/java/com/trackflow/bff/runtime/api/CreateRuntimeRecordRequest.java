package com.trackflow.bff.runtime.api;

import java.util.Map;

/**
 * Frontend-safe request for creating a runtime record from an active template.
 * The BFF keeps this shape generic so future dynamic forms can send template fields
 * without exposing backend runtime internals.
 */
public record CreateRuntimeRecordRequest(
        Map<String, Object> fieldValues
) {
}
