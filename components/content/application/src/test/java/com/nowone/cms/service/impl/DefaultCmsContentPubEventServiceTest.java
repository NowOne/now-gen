package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.service.CmsContentPubEventService;
import com.nowone.cms.service.CmsContentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/** Mockito로 수동 operation의 상태·발행 위임·실패 초기화를 검증한다. */
class DefaultCmsContentPubEventServiceTest {
    private CmsContentPubEventRepository cmsContentPubEventRepository;
    private CmsContentRepository cmsContentRepository;
    private CmsContentRevisionRepository cmsContentRevisionRepository;
    private CmsContentService cmsContentService;
    private DefaultCmsContentPubEventService service;

    @BeforeEach
    void 준비한다() {
        cmsContentPubEventRepository = mock(CmsContentPubEventRepository.class);
        cmsContentRepository = mock(CmsContentRepository.class);
        cmsContentRevisionRepository = mock(CmsContentRevisionRepository.class);
        cmsContentService = mock(CmsContentService.class);
        service = new DefaultCmsContentPubEventService(
                () -> "event",
                cmsContentPubEventRepository,
                mock(EventPublisher.class),
                cmsContentRepository,
                cmsContentRevisionRepository,
                cmsContentService);
        service = spy(service);
        doReturn(true).when(service).schedulingEnabled();
        when(cmsContentPubEventRepository.contentId("event")).thenReturn("c");
        when(cmsContentRepository.getForUpdate("c"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid("c")
                        .compOid("company")
                        .draftRevOid("r")
                        .cntType("POST")
                        .itemStatus("ENABLED")
                        .cntStatus("REVIEW")
                        .build());
        when(cmsContentRevisionRepository.get("r"))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .oid("r")
                        .cntOid("c")
                        .compOid("company")
                        .build());
        when(cmsContentPubEventRepository.add(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(cmsContentPubEventRepository.edit(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void 예약은_작업중_리비전을_고정하고_중복은_거부한다() {
        CmsContentPubEvent.DTO saved = service.schedule("c", 99L);
        assertEquals("SCHEDULED", saved.getPubStatus());
        assertEquals("r", saved.getRevOid());
        assertEquals("c:99", saved.getSchedKey());
        assertEquals(0, saved.getRetryCount());
        when(cmsContentPubEventRepository.getFirst(any(SearchParam.class))).thenReturn(saved);
        assertEquals(
                "DUPLICATE_SCHEDULE",
                assertThrows(CmException.class, () -> service.schedule("c", 99L))
                        .getErrorId());
    }

    @Test
    void 즉시_발행은_대기와_실패만_허용하고_발행을_위임한다() {
        for (String state : java.util.List.of("SCHEDULED", "FAILED")) {
            event(state);
            CmsContentPubEvent.DTO published = service.publishNow("event");
            assertEquals("PUBLISHED", published.getPubStatus());
            assertNotNull(published.getPublishedTime());
            assertEquals(99L, published.getScheduledTime());
        }
        verify(cmsContentService, times(2)).publishRevision("c", "r");
        event("PUBLISHED");
        assertThrows(CmException.class, () -> service.publishNow("event"));
        verifyNoMoreInteractions(cmsContentService);
    }

    @Test
    void 취소와_공개해제는_각각_정해진_시작상태만_허용한다() {
        event("SCHEDULED");
        assertEquals("CANCELED", service.cancel("event").getPubStatus());
        event("RUNNING");
        assertThrows(CmException.class, () -> service.cancel("event"));
        CmsContentPubEvent.DTO current = event("PUBLISHED");
        when(cmsContentPubEventRepository.latestPublication("c", "r")).thenReturn(current);
        when(cmsContentRepository.getForUpdate("c"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid("c")
                        .cntType("POST")
                        .liveRevOid("r")
                        .build());
        assertEquals("UNPUBLISHED", service.unpublish("event").getPubStatus());
        verify(cmsContentRepository).withdraw("c");
        event("FAILED");
        assertThrows(CmException.class, () -> service.unpublish("event"));
        verifyNoInteractions(cmsContentService);
    }

    @Test
    void 재큐잉은_실패만_허용하고_실패정보를_지운다() {
        event("FAILED");
        CmsContentPubEvent.DTO saved = service.requeue("event");
        assertEquals("SCHEDULED", saved.getPubStatus());
        assertEquals(3, saved.getRetryCount());
        assertNull(saved.getErrorCode());
        assertNull(saved.getErrorMessage());
        assertNull(saved.getFailedTime());
        event("SCHEDULED");
        assertThrows(CmException.class, () -> service.requeue("event"));
        verifyNoInteractions(cmsContentService);
    }

    /** 발행 위임 이전에 실패해야 하는 도메인 오류를 각각 확인한다. */
    @Test
    void 콘텐츠와_리비전_부재와_보관_상태는_발행하지_않는다() {
        event("SCHEDULED");
        when(cmsContentRepository.getForUpdate("c")).thenReturn(null);
        assertEquals(
                "CONTENT_NOT_FOUND",
                assertThrows(CmException.class, () -> service.publishNow("event"))
                        .getErrorId());
        when(cmsContentRepository.getForUpdate("c"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid("c")
                        .compOid("company")
                        .cntType("POST")
                        .cntStatus("ARCHIVED")
                        .build());
        assertEquals(
                "CONTENT_STATUS_INVALID",
                assertThrows(CmException.class, () -> service.publishNow("event"))
                        .getErrorId());
        when(cmsContentRepository.getForUpdate("c"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid("c")
                        .compOid("company")
                        .cntType("POST")
                        .cntStatus("REVIEW")
                        .build());
        when(cmsContentRevisionRepository.get("r")).thenReturn(null);
        assertEquals(
                "REVISION_NOT_FOUND",
                assertThrows(CmException.class, () -> service.publishNow("event"))
                        .getErrorId());
        verifyNoInteractions(cmsContentService);
    }

    // SCENE 발행 재검증 실패의 이벤트 상태 종료(Stage 3) ==========================

    /** SCENE 실행 불가 정의로 발행(실행용 재검증)이 실패하면 이벤트는 FAILED 로 끝난다. */
    @Test
    void SCENE_실행_불가는_발행_실패로_FAILED를_기록한다() {
        // 어워커 경로(processDue)의 자기 참조 프록시를 흉내낸다.
        CmsContentPubEventService self = mock(DefaultCmsContentPubEventService.class);
        ObjectProvider<CmsContentPubEventService> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(self);
        DefaultCmsContentPubEventService worker = new DefaultCmsContentPubEventService(
                () -> "event",
                cmsContentPubEventRepository,
                mock(EventPublisher.class),
                cmsContentRepository,
                cmsContentRevisionRepository,
                cmsContentService,
                provider);

        CmsContentPubEvent.DTO scheduled = event("SCHEDULED");
        when(cmsContentPubEventRepository.findDue(anyLong(), anyInt())).thenReturn(java.util.List.of(scheduled));
        when(self.claimDue("event")).thenReturn(true);
        // 발행 위임(publishRevision 의 SCENE 실행용 재검증)이 실행 불가 정의로 실패한다.
        when(self.publishClaimed("event"))
                .thenThrow(new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntBody.name"}));

        worker.processDue(10);

        // 검증 실패는 PUBLISH_FAILED 로 기록되어 이벤트가 FAILED 로 종료된다.
        verify(self).failDue(eq("event"), eq("PUBLISH_FAILED"), anyString());
    }

    /** SCENE 실행 불가 정의는 즉시 발행에서도 검증 오류로 그대로 실패한다. */
    @Test
    void SCENE_실행_불가는_즉시_발행에서_그대로_실패한다() {
        event("SCHEDULED");
        when(cmsContentService.publishRevision("c", "r"))
                .thenThrow(new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntBody.name"}));

        CmException exception = assertThrows(CmException.class, () -> service.publishNow("event"));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
        // PUBLISHED 전환은 일어나지 않는다.
        verify(cmsContentPubEventRepository, never()).edit(argThat(dto -> "PUBLISHED".equals(dto.getPubStatus())));
    }

    /**
     * 조회와 잠금 재조회에 같은 실패 이력을 주어 명령 결과를 비교한다.
     *
     * @param state 이벤트 상태
     * @return 준비된 이벤트 행
     */
    private CmsContentPubEvent.DTO event(String state) {
        CmsContentPubEvent.DTO event = CmsContentPubEvent.DTO
                .builder()
                .oid("event")
                .compOid("company")
                .cntOid("c")
                .revOid("r")
                .scheduledTime(99L)
                .pubStatus(state)
                .retryCount(2)
                .errorCode("PUBLISH_FAILED")
                .errorMessage("failure")
                .failedTime(1L)
                .build();
        when(cmsContentPubEventRepository.get("event")).thenReturn(event);
        when(cmsContentPubEventRepository.getForUpdate("event")).thenReturn(event);
        return event;
    }
}
