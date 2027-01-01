package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst.ContentStatus;
import com.nowone.cms.cmm.constant.CmsConst.ContentType;
import com.nowone.cms.cmm.constant.CmsConst.PubStatus;
import com.nowone.cms.cmm.constant.CmsConst.ReviewType;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import org.junit.jupiter.api.Test;

class CmsPublicationPolicyTest {
    private static final long DUE = 100L;

    private CmsContentPubEvent.DTO event(String status) {
        return CmsContentPubEvent.DTO
                .builder()
                .revOid("A")
                .pubStatus(status)
                .scheduledTime(DUE)
                .build();
    }

    /** 같은 승인도 예약이 있으면 승인만 기록하고, 예약이 없으면 검토한 A를 즉시 공개한다. */
    @Test
    void approvalDependsOnReservation() {
        CmsContentPubEvent.DTO waiting = event(PubStatus.WAITING);
        assertEquals(new CmsPublicationPolicy.Publish("A"), CmsPublicationPolicy.review(ReviewType.APPROVE, "A", null));
        assertEquals(
                new CmsPublicationPolicy.UpdateSchedule(PubStatus.APPROVED, ContentStatus.DRAFT),
                CmsPublicationPolicy.review(ReviewType.APPROVE, "A", waiting));
        assertEquals(
                new CmsPublicationPolicy.UpdateSchedule(PubStatus.CANCELED, ContentStatus.DRAFT),
                CmsPublicationPolicy.review(ReviewType.REJECT, "A", waiting));
        assertEquals(
                new CmsPublicationPolicy.ChangeStatus(ContentStatus.REVIEW),
                CmsPublicationPolicy.review(ReviewType.SUBMIT, "A", waiting));
    }

    /** 다른 초안 B 또는 이미 승인된 예약으로 다시 승인하면 예약의 대상이 바뀌므로 거부한다. */
    @Test
    void rejectsStaleReview() {
        assertThrows(
                CmException.class,
                () -> CmsPublicationPolicy.review(ReviewType.APPROVE, "B", event(PubStatus.WAITING)));
        assertThrows(
                CmException.class,
                () -> CmsPublicationPolicy.review(ReviewType.APPROVE, "A", event(PubStatus.APPROVED)));
    }

    /** 게시글은 예약 즉시 대기열에 들어가지만 구버전 공식 문서의 같은 상태는 승인 대기로 돌린다. */
    @Test
    void scheduledDoesNotProveApproval() {
        assertEquals(PubStatus.SCHEDULED, CmsPublicationPolicy.initialStatus(ContentType.POST));
        assertEquals(PubStatus.WAITING, CmsPublicationPolicy.initialStatus("PAGE"));
        assertTrue(CmsPublicationPolicy.needsApproval("PAGE", PubStatus.SCHEDULED));
        assertFalse(CmsPublicationPolicy.needsApproval(ContentType.POST, PubStatus.SCHEDULED));
        assertFalse(CmsPublicationPolicy.needsApproval("PAGE", PubStatus.APPROVED));
    }

    /** 예약 직전과 정각을 나눠 공식 문서는 승인과 시각을 모두 충족해야 선점되는지 확인한다. */
    @Test
    void requiresApprovalAndTime() {
        assertFalse(CmsPublicationPolicy.canClaim("PAGE", event(PubStatus.APPROVED), DUE - 1));
        assertTrue(CmsPublicationPolicy.canClaim("PAGE", event(PubStatus.APPROVED), DUE));
        assertFalse(CmsPublicationPolicy.canClaim("PAGE", event(PubStatus.SCHEDULED), DUE));
        assertTrue(CmsPublicationPolicy.canClaim(ContentType.POST, event(PubStatus.SCHEDULED), DUE));
        assertFalse(CmsPublicationPolicy.canClaim(ContentType.POST, event(PubStatus.APPROVED), DUE));
    }

    /** 승인 후 초안이 B로 바뀌어도 발행 대상은 예약한 A이고, 미승인 선점이나 이른 실행은 거부한다. */
    @Test
    void onlyPublishesReservedRevision() {
        CmsContent.DTO content = CmsContent.DTO
                .builder()
                .cntType("PAGE")
                .cntStatus(ContentStatus.DRAFT)
                .draftRevOid("B")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        CmsContentPubEvent.DTO running = event(PubStatus.APPROVED_RUNNING);
        assertEquals("A", CmsPublicationPolicy.revisionToPublish(content, running, DUE));
        assertDoesNotThrow(() -> CmsPublicationPolicy.checkPublication(content, running, "A", DUE));
        assertThrows(CmException.class, () -> CmsPublicationPolicy.checkPublication(content, running, "B", DUE));
        assertThrows(
                CmException.class,
                () -> CmsPublicationPolicy.checkPublication(content, event(PubStatus.RUNNING), "A", DUE));
        assertThrows(CmException.class, () -> CmsPublicationPolicy.revisionToPublish(content, running, DUE - 1));
    }
}
