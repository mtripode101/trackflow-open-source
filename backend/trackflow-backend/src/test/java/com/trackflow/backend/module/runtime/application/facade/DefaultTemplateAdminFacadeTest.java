package com.trackflow.backend.module.runtime.application.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.trackflow.backend.module.runtime.api.CreateTemplateDraftRequest;
import com.trackflow.backend.module.runtime.api.TemplateDraftResponse;
import com.trackflow.backend.module.runtime.api.TemplatePublicationResponse;
import com.trackflow.backend.module.runtime.api.TemplateValidationResultResponse;
import com.trackflow.backend.module.runtime.application.TemplateDraftService;
import com.trackflow.backend.module.runtime.application.TemplatePublicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultTemplateAdminFacadeTest {

    @Mock
    private TemplateDraftService templateDraftService;

    @Mock
    private TemplatePublicationService templatePublicationService;

    private DefaultTemplateAdminFacade facade;

    @BeforeEach
    void setUp() {
        facade = new DefaultTemplateAdminFacade(
                templateDraftService,
                templatePublicationService
        );
    }

    @Test
    void createDraftDelegatesToDraftService() {
        CreateTemplateDraftRequest request = mock(CreateTemplateDraftRequest.class);
        TemplateDraftResponse response = mock(TemplateDraftResponse.class);

        given(templateDraftService.createDraft(request)).willReturn(response);

        assertThat(facade.createDraft(request)).isSameAs(response);
        verify(templateDraftService).createDraft(request);
    }

    @Test
    void getDraftDelegatesToDraftService() {
        TemplateDraftResponse response = mock(TemplateDraftResponse.class);

        given(templateDraftService.getDraft("reading-list")).willReturn(response);

        assertThat(facade.getDraft("reading-list")).isSameAs(response);
        verify(templateDraftService).getDraft("reading-list");
    }

    @Test
    void updateDraftDelegatesToDraftService() {
        CreateTemplateDraftRequest request = mock(CreateTemplateDraftRequest.class);
        TemplateDraftResponse response = mock(TemplateDraftResponse.class);

        given(templateDraftService.updateDraft("reading-list", request))
                .willReturn(response);

        assertThat(facade.updateDraft("reading-list", request)).isSameAs(response);
        verify(templateDraftService).updateDraft("reading-list", request);
    }

    @Test
    void validateDraftDelegatesToPublicationService() {
        TemplateValidationResultResponse response =
                mock(TemplateValidationResultResponse.class);

        given(templatePublicationService.validateDraftForPublication("reading-list"))
                .willReturn(response);

        assertThat(facade.validateDraft("reading-list")).isSameAs(response);
        verify(templatePublicationService).validateDraftForPublication("reading-list");
    }

    @Test
    void publishDraftDelegatesToPublicationService() {
        TemplatePublicationResponse response = mock(TemplatePublicationResponse.class);

        given(templatePublicationService.publishDraft("reading-list"))
                .willReturn(response);

        assertThat(facade.publishDraft("reading-list")).isSameAs(response);
        verify(templatePublicationService).publishDraft("reading-list");
    }
}
