package com.trackflow.backend.module.runtime.application;

import com.trackflow.backend.module.runtime.api.CreateNoteRequest;
import com.trackflow.backend.module.runtime.api.NoteResponse;

/**
 * Creates first-class notes for generic runtime records.
 */
public interface RecordNoteService {

    NoteResponse addNote(String recordId, CreateNoteRequest request);
}
