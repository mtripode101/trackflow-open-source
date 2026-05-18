package com.trackflow.backend.module.runtime.application.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.trackflow.backend.module.runtime.api.ChangeGenericRuntimeRecordStatusRequest;
import com.trackflow.backend.module.runtime.api.CreateGenericRuntimeNoteRequest;
import com.trackflow.backend.module.runtime.api.CreateGenericRuntimeRecordRequest;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordResponse;
import com.trackflow.backend.module.runtime.api.GenericRuntimeRecordSummaryResponse;
import com.trackflow.backend.module.runtime.api.GenericRuntimeTimelineItemResponse;
import com.trackflow.backend.module.runtime.api.UpdateGenericRuntimeRecordRequest;
import com.trackflow.backend.module.runtime.application.GenericRecordRuntimeService;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultRuntimeApplicationFacadeTest {

    @Mock
    private GenericRecordRuntimeService genericRecordRuntimeService;

    @Test
    void createRecordDelegatesToRuntimeService() {
        CreateGenericRuntimeRecordRequest request = new CreateGenericRuntimeRecordRequest(
                "workspace-1",
                "module-1",
                "actor-1",
                Map.of("title", "Record")
        );
        GenericRuntimeRecordResponse response = new GenericRuntimeRecordResponse(
                "record-1",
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

        given(genericRecordRuntimeService.createRecord("template-1", request)).willReturn(response);

        DefaultRuntimeApplicationFacade facade = new DefaultRuntimeApplicationFacade(genericRecordRuntimeService);

        assertThat(facade.createRecord("template-1", request)).isSameAs(response);
        verify(genericRecordRuntimeService).createRecord("template-1", request);
    }

    @Test
    void listRecordsDelegatesToRuntimeService() {
        GenericRuntimeRecordSummaryResponse response = summaryResponse();

        given(genericRecordRuntimeService.listRecords("template-1", "workspace-1", "module-1"))
                .willReturn(List.of(response));

        DefaultRuntimeApplicationFacade facade = new DefaultRuntimeApplicationFacade(genericRecordRuntimeService);

        assertThat(facade.listRecords("template-1", "workspace-1", "module-1")).containsExactly(response);
        verify(genericRecordRuntimeService).listRecords("template-1", "workspace-1", "module-1");
    }

    @Test
    void getRecordDelegatesToRuntimeService() {
        GenericRuntimeRecordSummaryResponse response = summaryResponse();

        given(genericRecordRuntimeService.getRecord("template-1", "REC-1", "workspace-1", "module-1"))
                .willReturn(response);

        DefaultRuntimeApplicationFacade facade = new DefaultRuntimeApplicationFacade(genericRecordRuntimeService);

        assertThat(facade.getRecord("template-1", "REC-1", "workspace-1", "module-1")).isSameAs(response);
        verify(genericRecordRuntimeService).getRecord("template-1", "REC-1", "workspace-1", "module-1");
    }

    @Test
    void changeStatusDelegatesToRuntimeService() {
        ChangeGenericRuntimeRecordStatusRequest request = new ChangeGenericRuntimeRecordStatusRequest(
                "workspace-1",
                "module-1",
                "actor-1",
                "in-progress"
        );
        GenericRuntimeRecordSummaryResponse response = summaryResponse();

        given(genericRecordRuntimeService.changeStatus("template-1", "REC-1", request)).willReturn(response);

        DefaultRuntimeApplicationFacade facade = new DefaultRuntimeApplicationFacade(genericRecordRuntimeService);

        assertThat(facade.changeStatus("template-1", "REC-1", request)).isSameAs(response);
        verify(genericRecordRuntimeService).changeStatus("template-1", "REC-1", request);
    }

    @Test
    void updateRecordDelegatesToRuntimeService() {
        UpdateGenericRuntimeRecordRequest request = new UpdateGenericRuntimeRecordRequest(
                "workspace-1",
                "module-1",
                "actor-1",
                Map.of("title", "Updated")
        );
        GenericRuntimeRecordSummaryResponse response = summaryResponse();

        given(genericRecordRuntimeService.updateRecord("template-1", "REC-1", request)).willReturn(response);

        DefaultRuntimeApplicationFacade facade = new DefaultRuntimeApplicationFacade(genericRecordRuntimeService);

        assertThat(facade.updateRecord("template-1", "REC-1", request)).isSameAs(response);
        verify(genericRecordRuntimeService).updateRecord("template-1", "REC-1", request);
    }

    @Test
    void getTimelineDelegatesToRuntimeService() {
        GenericRuntimeTimelineItemResponse item = timelineItem();

        given(genericRecordRuntimeService.getTimeline("template-1", "REC-1", "workspace-1", "module-1"))
                .willReturn(List.of(item));

        DefaultRuntimeApplicationFacade facade = new DefaultRuntimeApplicationFacade(genericRecordRuntimeService);

        assertThat(facade.getTimeline("template-1", "REC-1", "workspace-1", "module-1")).containsExactly(item);
        verify(genericRecordRuntimeService).getTimeline("template-1", "REC-1", "workspace-1", "module-1");
    }

    @Test
    void addNoteDelegatesToRuntimeService() {
        CreateGenericRuntimeNoteRequest request = new CreateGenericRuntimeNoteRequest(
                "workspace-1",
                "module-1",
                "actor-1",
                "Note"
        );
        GenericRuntimeTimelineItemResponse item = timelineItem();

        given(genericRecordRuntimeService.addNote("template-1", "REC-1", request)).willReturn(item);

        DefaultRuntimeApplicationFacade facade = new DefaultRuntimeApplicationFacade(genericRecordRuntimeService);

        assertThat(facade.addNote("template-1", "REC-1", request)).isSameAs(item);
        verify(genericRecordRuntimeService).addNote("template-1", "REC-1", request);
    }

    private static GenericRuntimeRecordSummaryResponse summaryResponse() {
        return new GenericRuntimeRecordSummaryResponse(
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

    private static GenericRuntimeTimelineItemResponse timelineItem() {
        return new GenericRuntimeTimelineItemResponse(
                "runtime_record_created",
                OffsetDateTime.parse("2026-05-17T10:00:00Z"),
                "actor-1",
                "Created record",
                Map.of("publicId", "REC-1")
        );
    }
}
