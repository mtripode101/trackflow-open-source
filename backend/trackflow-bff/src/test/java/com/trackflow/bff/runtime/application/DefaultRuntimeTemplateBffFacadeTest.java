package com.trackflow.bff.runtime.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.trackflow.bff.runtime.api.ChangeRuntimeRecordStatusRequest;
import com.trackflow.bff.runtime.api.CreateRuntimeNoteRequest;
import com.trackflow.bff.runtime.api.CreateRuntimeRecordRequest;
import com.trackflow.bff.runtime.api.RuntimeRecordListResponse;
import com.trackflow.bff.runtime.api.RuntimeRecordResponse;
import com.trackflow.bff.runtime.api.RuntimeTimelineItemResponse;
import com.trackflow.bff.runtime.api.RuntimeTimelineResponse;
import com.trackflow.bff.runtime.api.UpdateRuntimeRecordRequest;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultRuntimeTemplateBffFacadeTest {

    @Mock
    private RuntimeTemplateBffService runtimeTemplateBffService;

    @Test
    void listRecordsDelegatesToBffService() {
        RuntimeRecordListResponse response = new RuntimeRecordListResponse(List.of(recordResponse()));

        given(runtimeTemplateBffService.listRecords("template-1")).willReturn(response);

        RuntimeTemplateBffFacade facade = new DefaultRuntimeTemplateBffFacade(runtimeTemplateBffService);

        assertThat(facade.listRecords("template-1")).isSameAs(response);
        verify(runtimeTemplateBffService).listRecords("template-1");
    }

    @Test
    void getRecordDelegatesToBffService() {
        RuntimeRecordResponse response = recordResponse();

        given(runtimeTemplateBffService.getRecord("template-1", "REC-1")).willReturn(response);

        RuntimeTemplateBffFacade facade = new DefaultRuntimeTemplateBffFacade(runtimeTemplateBffService);

        assertThat(facade.getRecord("template-1", "REC-1")).isSameAs(response);
        verify(runtimeTemplateBffService).getRecord("template-1", "REC-1");
    }

    @Test
    void createRecordDelegatesToBffService() {
        CreateRuntimeRecordRequest request = new CreateRuntimeRecordRequest(Map.of("title", "Record"));
        RuntimeRecordResponse response = recordResponse();

        given(runtimeTemplateBffService.createRecord("template-1", request)).willReturn(response);

        RuntimeTemplateBffFacade facade = new DefaultRuntimeTemplateBffFacade(runtimeTemplateBffService);

        assertThat(facade.createRecord("template-1", request)).isSameAs(response);
        verify(runtimeTemplateBffService).createRecord("template-1", request);
    }

    @Test
    void changeStatusDelegatesToBffService() {
        ChangeRuntimeRecordStatusRequest request = new ChangeRuntimeRecordStatusRequest("done");
        RuntimeRecordResponse response = recordResponse();

        given(runtimeTemplateBffService.changeStatus("template-1", "REC-1", request)).willReturn(response);

        RuntimeTemplateBffFacade facade = new DefaultRuntimeTemplateBffFacade(runtimeTemplateBffService);

        assertThat(facade.changeStatus("template-1", "REC-1", request)).isSameAs(response);
        verify(runtimeTemplateBffService).changeStatus("template-1", "REC-1", request);
    }

    @Test
    void updateRecordDelegatesToBffService() {
        UpdateRuntimeRecordRequest request = new UpdateRuntimeRecordRequest(Map.of("title", "Updated"));
        RuntimeRecordResponse response = recordResponse();

        given(runtimeTemplateBffService.updateRecord("template-1", "REC-1", request)).willReturn(response);

        RuntimeTemplateBffFacade facade = new DefaultRuntimeTemplateBffFacade(runtimeTemplateBffService);

        assertThat(facade.updateRecord("template-1", "REC-1", request)).isSameAs(response);
        verify(runtimeTemplateBffService).updateRecord("template-1", "REC-1", request);
    }

    @Test
    void getTimelineDelegatesToBffService() {
        RuntimeTimelineResponse response = new RuntimeTimelineResponse(List.of(timelineItem()));

        given(runtimeTemplateBffService.getTimeline("template-1", "REC-1")).willReturn(response);

        RuntimeTemplateBffFacade facade = new DefaultRuntimeTemplateBffFacade(runtimeTemplateBffService);

        assertThat(facade.getTimeline("template-1", "REC-1")).isSameAs(response);
        verify(runtimeTemplateBffService).getTimeline("template-1", "REC-1");
    }

    @Test
    void addNoteDelegatesToBffService() {
        CreateRuntimeNoteRequest request = new CreateRuntimeNoteRequest("Note");
        RuntimeTimelineItemResponse response = timelineItem();

        given(runtimeTemplateBffService.addNote("template-1", "REC-1", request)).willReturn(response);

        RuntimeTemplateBffFacade facade = new DefaultRuntimeTemplateBffFacade(runtimeTemplateBffService);

        assertThat(facade.addNote("template-1", "REC-1", request)).isSameAs(response);
        verify(runtimeTemplateBffService).addNote("template-1", "REC-1", request);
    }

    private static RuntimeRecordResponse recordResponse() {
        return new RuntimeRecordResponse(
                "REC-1",
                "template-1",
                1,
                "runtime-record",
                "new",
                "actor-1",
                "actor-1",
                OffsetDateTime.parse("2026-05-17T10:00:00Z"),
                Map.of("title", "Record")
        );
    }

    private static RuntimeTimelineItemResponse timelineItem() {
        return new RuntimeTimelineItemResponse(
                "runtime_record_created",
                OffsetDateTime.parse("2026-05-17T10:00:00Z"),
                "actor-1",
                "Created runtime record",
                Map.of("publicId", "REC-1")
        );
    }
}
