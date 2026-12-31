package com.nowone.cms.graphql.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.graphql.service.CmsContentGqlService.Publication;
import com.nowone.cms.service.CmsContentPubEventService;
import com.nowone.cms.service.CmsContentRevisionService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsContentTaxonService;
import org.junit.jupiter.api.Test;

class DefaultCmsContentGqlServiceTest {
    private final CmsContentService content = mock(CmsContentService.class);
    private final CmsContentPubEventService events = mock(CmsContentPubEventService.class);
    private final CmsContentRevisionService revisions = mock(CmsContentRevisionService.class);
    private final CmAccessChecker access = mock(CmAccessChecker.class);
    private final DefaultCmsContentGqlService service = new DefaultCmsContentGqlService(
            content,
            mock(CmsContentTaxonService.class),
            events,
            revisions,
            access,
            java.util.Optional.empty(),
            mock(com.nowone.cms.service.CmsContentMediaRefService.class));

    /** 목록 권한만 있는 사용자는 쓰기 명령과 공개본을 받지 않고 게시판과 발행 상태로도 탐색할 수 없다. */
    @Test
    void listOnly() {
        when(access.check("reader", "GQL:CmsContentQuery.listWithPage")).thenReturn(true);
        when(content.posts("제목", "", "", "", 10, 10))
                .thenReturn(new com.nowone.cms.persistence.CmsContentRepository.ListPage(
                        java.util.List.of(CmsContent.DTO.builder().oid("one").build()), 11, java.util.Map.of()));
        com.nowone.cms.graphql.service.CmsContentGqlService.Page page =
                service.posts("제목", "", "", "", 1, 10, "reader");
        assertFalse(page.canAdd());
        assertFalse(page.canEdit());
        assertFalse(page.canRemove());
        assertTrue(page.histories().isEmpty());
        assertNull(page.list().getFirst().publication());
        assertThrows(
                com.nowone.cm.exception.CmException.class, () -> service.posts("", "board", "", "", 0, 10, "reader"));
        assertThrows(
                com.nowone.cm.exception.CmException.class,
                () -> service.posts("", "", "PUBLISHED", "", 0, 10, "reader"));
        assertThrows(com.nowone.cm.exception.CmException.class, () -> service.posts("", "", "", "", 0, 10, "other"));
    }

    /** 일반 목록 조회 권한만으로 휴지통의 제목이나 건수를 알 수 없다. */
    @Test
    void deniesTrashToReaders() {
        when(access.check("reader", "GQL:CmsContentQuery.listWithPage")).thenReturn(true);
        assertThrows(
                com.nowone.cm.exception.CmException.class, () -> service.posts("", "", "TRASH", "", 0, 10, "reader"));
        verifyNoInteractions(content);
    }

    /** 글 조회와 편집이 허용돼도 복원·삭제·예약 취소 권한을 각각 검사한다. */
    @Test
    void checksRecoveryPermissions() {
        when(access.check(anyString(), anyString())).thenReturn(true);
        when(access.check("reader", "GQL:CmsContentMutation.recover")).thenReturn(false);
        when(access.check("reader", "GQL:CmsContentQuery.revisions")).thenReturn(false);
        when(access.check("reader", "GQL:CmsContentPubEventMutation.cancel")).thenReturn(false);
        assertThrows(com.nowone.cm.exception.CmException.class, () -> service.history("post", "reader"));
        assertThrows(
                com.nowone.cm.exception.CmException.class, () -> service.restore("post", "old", "draft", "reader"));
        assertThrows(com.nowone.cm.exception.CmException.class, () -> service.trash("post", "draft", 1L, "reader"));
        assertThrows(com.nowone.cm.exception.CmException.class, () -> service.recover("post", "draft", 1L, "reader"));
        verifyNoInteractions(content);
    }

    private void draft(String type, String status) {
        when(content.getContent("article"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid("article")
                        .draftRevOid("draft")
                        .ownerUserOid("author")
                        .cntTitle("초안")
                        .cntStatus(status)
                        .cntType(type)
                        .itemStatus("ENABLED")
                        .build());
        version("draft", 3);
    }

    private void version(String oid, int number) {
        when(revisions.get(oid))
                .thenReturn(CmsContentRevision.DTO
                        .builder()
                        .cntOid("article")
                        .oid(oid)
                        .versionNo(number)
                        .build());
    }

    /** 같은 게시판 초안에서도 서버의 게시 권한과 회사별 워커 설정은 별도로 반영해야 한다. */
    @Test
    void publicationReflectsCommandPermissions() {
        draft("POST", "DRAFT");
        assertFalse(service.publication("article", "author").canPublish());
        when(access.check("author", "GQL:CmsContentMutation.publishImmediately"))
                .thenReturn(true);
        Publication state = service.publication("article", "author");
        assertTrue(state.canPublish());
        assertFalse(state.canSubmit());
        assertFalse(state.canManage());
        assertFalse(state.scheduleEnabled());
        assertNull(state.liveRevOid());
        when(events.schedulingEnabled()).thenReturn(true);
        when(access.check("author", "GQL:CmsContentPubEventMutation.schedule")).thenReturn(true);
        state = service.publication("article", "author");
        assertTrue(state.canManage());
        assertTrue(state.scheduleEnabled());
    }

    /** 공개본·예약본·수정본이 각각 다를 때 승인된 예약을 덮어쓰는 명령이 보이면 안 된다. */
    @Test
    void distinguishesLiveScheduledAndDraftVersions() {
        draft("PAGE", "DRAFT");
        version("live", 1);
        version("booked", 2);
        when(access.check(anyString(), anyString())).thenReturn(true);
        when(content.getLiveContent("article"))
                .thenReturn(CmsContent.DTO.builder().liveRevOid("live").build());
        when(events.activeSchedule("article"))
                .thenReturn(CmsContentPubEvent.DTO
                        .builder()
                        .oid("event")
                        .cntOid("article")
                        .revOid("booked")
                        .pubStatus("APPROVED")
                        .build());
        Publication state = service.publication("article", "author");
        assertEquals(1, state.liveVersion());
        assertEquals(2, state.eventVersion());
        assertEquals(3, state.draftVersion());
        assertTrue(state.canCancel());
        assertTrue(state.canStop());
        assertFalse(state.canManage());
        assertFalse(state.canSubmit());
        assertFalse(state.canPublish());
    }

    /** 검토자가 작성자와 같으면 권한과 무관하게 승인을 숨기고 다른 담당자에게만 승인·반려를 제공한다. */
    @Test
    void onlyIndependentReviewerCanApprove() {
        draft("DOC", "REVIEW");
        when(access.check(anyString(), anyString())).thenReturn(true);
        when(events.activeSchedule("article"))
                .thenReturn(CmsContentPubEvent.DTO
                        .builder()
                        .oid("event")
                        .cntOid("article")
                        .revOid("draft")
                        .pubStatus("WAITING")
                        .build());
        assertFalse(service.publication("article", "author").canReview());
        assertTrue(service.publication("article", "reviewer").canReview());
        when(access.check("reviewer", "GQL:CmsContentMutation.approveReview")).thenReturn(false);
        assertFalse(service.publication("article", "reviewer").canReview());
    }

    /** 워커가 기록한 도메인 오류만 구분하고 알 수 없는 내부 예외는 그대로 내보내지 않는다. */
    @Test
    void publicationFailureExplainsWhatToFix() {
        draft("POST", "DRAFT");
        CmsContentPubEvent.DTO failed = CmsContentPubEvent.DTO
                .builder()
                .oid("event")
                .cntOid("article")
                .revOid("draft")
                .pubStatus("FAILED")
                .errorCode("PUBLISH_FAILED")
                .errorMessage("CONTENT_STATUS_INVALID")
                .build();
        when(events.activeSchedule("article"))
                .thenReturn(
                        failed,
                        failed.toBuilder().errorMessage("REVISION_NOT_FOUND").build(),
                        failed.toBuilder()
                                .errorMessage("db error internal detail")
                                .build());
        assertEquals(
                "CONTENT_STATUS_INVALID",
                service.publication("article", "author").event().errorCode());
        assertEquals(
                "REVISION_NOT_FOUND",
                service.publication("article", "author").event().errorCode());
        assertFalse(
                service.publication("article", "author").event().errorMessage().contains("internal detail"));
    }

    /** 내부 예외를 포함한 실패 이벤트는 담당자의 재시도 권한과 안전한 원인 코드만 표시해야 한다. */
    @Test
    void failureDoesNotExposeInternalException() {
        draft("POST", "DRAFT");
        when(events.schedulingEnabled()).thenReturn(true);
        when(events.activeSchedule("article"))
                .thenReturn(CmsContentPubEvent.DTO
                        .builder()
                        .oid("event")
                        .cntOid("article")
                        .revOid("draft")
                        .pubStatus("FAILED")
                        .errorCode("CLAIM_TIMEOUT")
                        .errorMessage("internal detail")
                        .build());
        assertFalse(service.publication("article", "author").canRetry());
        when(access.check("author", "GQL:CmsContentPubEventMutation.requeue")).thenReturn(true);
        Publication state = service.publication("article", "author");
        assertTrue(state.canRetry());
        assertFalse(state.canPublish());
        assertEquals("CLAIM_TIMEOUT", state.event().errorCode());
        assertTrue(state.event().errorMessage().contains("15분"));
        assertFalse(state.event().errorMessage().contains("internal detail"));
    }
}
