package com.trackflow.backend.module.runtime.application.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.trackflow.backend.module.runtime.api.ChangeRecordStatusRequest;
import com.trackflow.backend.module.runtime.api.CreateNoteRequest;
import com.trackflow.backend.module.runtime.api.NoteResponse;
import com.trackflow.backend.module.runtime.api.RecordListItemResponse;
import com.trackflow.backend.module.runtime.api.RecordStatusResponse;
import com.trackflow.backend.module.runtime.api.TimelineEntryResponse;
import com.trackflow.backend.module.runtime.application.RecordNoteService;
import com.trackflow.backend.module.runtime.application.RecordQueryService;
import com.trackflow.backend.module.runtime.application.RecordStatusService;
import com.trackflow.backend.module.runtime.application.RecordTimelineService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultRecordRuntimeFacadeTest {

    @Mock
    private RecordStatusService recordStatusService;

    @Mock
    private RecordNoteService recordNoteService;

    @Mock
    private RecordTimelineService recordTimelineService;

    @Mock
    private RecordQueryService recordQueryService;

    private DefaultRecordRuntimeFacade facade;

    @BeforeEach
    void setUp() {
        facade = new DefaultRecordRuntimeFacade(
                recordStatusService,
                recordNoteService,
                recordTimelineService,
                recordQueryService
        );
    }

    @Test
    void listRecordsDelegatesToQueryService() {
        RecordListItemResponse response = mock(RecordListItemResponse.class);
        List<RecordListItemResponse> expected = List.of(response);

        given(recordQueryService.listRecords("ws-001", "mod-001", "application"))
                .willReturn(expected);

        assertThat(facade.listRecords("ws-001", "mod-001", "application"))
                .isSameAs(expected);

        verify(recordQueryService).listRecords("ws-001", "mod-001", "application");
    }

    @Test
    void changeStatusDelegatesToStatusService() {
        ChangeRecordStatusRequest request = mock(ChangeRecordStatusRequest.class);
        RecordStatusResponse response = mock(RecordStatusResponse.class);

        given(recordStatusService.changeStatus("app-001", request))
                .willReturn(response);

        assertThat(facade.changeStatus("app-001", request))
                .isSameAs(response);

        verify(recordStatusService).changeStatus("app-001", request);
    }

    @Test
    void addNoteDelegatesToNoteService() {
        CreateNoteRequest request = mock(CreateNoteRequest.class);
        NoteResponse response = mock(NoteResponse.class);

        given(recordNoteService.addNote("app-001", request))
                .willReturn(response);

        assertThat(facade.addNote("app-001", request))
                .isSameAs(response);

        verify(recordNoteService).addNote("app-001", request);
    }

    @Test
    void getTimelineDelegatesToTimelineService() {
        TimelineEntryResponse response = mock(TimelineEntryResponse.class);
        List<TimelineEntryResponse> expected = List.of(response);

        given(recordTimelineService.getTimeline("app-001", "ws-001", "mod-001"))
                .willReturn(expected);

        assertThat(facade.getTimeline("app-001", "ws-001", "mod-001"))
                .isSameAs(expected);

        verify(recordTimelineService).getTimeline("app-001", "ws-001", "mod-001");
    }
}
