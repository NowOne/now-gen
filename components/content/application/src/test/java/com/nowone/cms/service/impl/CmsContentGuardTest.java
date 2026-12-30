package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.service.util.CmsContentGuard;
import org.junit.jupiter.api.Test;

/**
 * {@link CmsContentGuard} 의 상태 전이·포인터 소유권 규칙 검증.
 *
 * <p>전이 기준은 {@code components/content/GLOSSARY.md} §5.2 이며, 자기 자신으로의 전이는 전이 맵에 없으므로
 * 별도로 판정한다. 리뷰 액션 규칙은 §5.5 이며 §5.2 의 일반 전이 맵보다 엄격하다.</p>
 */
class CmsContentGuardTest {

    @Test
    void 새_작업은_작성중과_게시중_상태에서만_시작할_수_있다() {
        assertTrue(CmsContentGuard.canStartNewDraft(CmsConst.ContentStatus.DRAFT));
        assertTrue(CmsContentGuard.canStartNewDraft(CmsConst.ContentStatus.PUBLISHED));

        // 리뷰 반려(REVIEW→DRAFT)와 복구(ARCHIVED→DRAFT)는 전용 operation 의 전이이므로 저장 경로가 수행하지 않는다.
        assertFalse(CmsContentGuard.canStartNewDraft(CmsConst.ContentStatus.REVIEW));
        assertFalse(CmsContentGuard.canStartNewDraft(CmsConst.ContentStatus.ARCHIVED));
        assertFalse(CmsContentGuard.canStartNewDraft(null));
        assertFalse(CmsContentGuard.canStartNewDraft("UNKNOWN"));
    }

    @Test
    void 게시_전이는_리뷰_상태에서만_허용한다() {
        assertTrue(CmsContentGuard.canPublish(CmsConst.ContentStatus.REVIEW));

        assertFalse(CmsContentGuard.canPublish(CmsConst.ContentStatus.DRAFT));
        assertFalse(CmsContentGuard.canPublish(CmsConst.ContentStatus.PUBLISHED));
        assertFalse(CmsContentGuard.canPublish(CmsConst.ContentStatus.ARCHIVED));
        assertFalse(CmsContentGuard.canPublish(null));
    }

    @Test
    void 서비스중_리비전_포인터가_유지되면_검사를_통과한다() {
        CmsContentGuard.assertLivePointerUnchanged(null, null);
        CmsContentGuard.assertLivePointerUnchanged("rev-1", "rev-1");
    }

    @Test
    void 서비스중_리비전_포인터가_바뀌면_거부한다() {
        CmException exception =
                assertThrows(CmException.class, () -> CmsContentGuard.assertLivePointerUnchanged("rev-1", "rev-2"));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());
    }

    @Test
    void 서비스중_리비전_포인터가_생기거나_사라지면_거부한다() {
        assertThrows(CmException.class, () -> CmsContentGuard.assertLivePointerUnchanged(null, "rev-1"));
        assertThrows(CmException.class, () -> CmsContentGuard.assertLivePointerUnchanged("rev-1", null));
    }

    @Test
    void 리뷰_제출은_작성중_상태에서만_허용한다() {
        CmsContentGuard.assertReviewActionAllowed(CmsConst.ReviewType.SUBMIT, CmsConst.ContentStatus.DRAFT);

        CmException exception = assertThrows(
                CmException.class,
                () -> CmsContentGuard.assertReviewActionAllowed(
                        CmsConst.ReviewType.SUBMIT, CmsConst.ContentStatus.REVIEW));
        assertEquals(CmErrorCode.INVALID_STATUS.getErrorId(), exception.getErrorId());
    }

    @Test
    void 리뷰_승인과_반려는_리뷰중_상태에서만_허용한다() {
        CmsContentGuard.assertReviewActionAllowed(CmsConst.ReviewType.APPROVE, CmsConst.ContentStatus.REVIEW);
        CmsContentGuard.assertReviewActionAllowed(CmsConst.ReviewType.REJECT, CmsConst.ContentStatus.REVIEW);

        assertThrows(
                CmException.class,
                () -> CmsContentGuard.assertReviewActionAllowed(
                        CmsConst.ReviewType.APPROVE, CmsConst.ContentStatus.DRAFT));
        assertThrows(
                CmException.class,
                () -> CmsContentGuard.assertReviewActionAllowed(
                        CmsConst.ReviewType.REJECT, CmsConst.ContentStatus.PUBLISHED));
        assertThrows(
                CmException.class,
                () -> CmsContentGuard.assertReviewActionAllowed(
                        CmsConst.ReviewType.REJECT, CmsConst.ContentStatus.ARCHIVED));
    }

    @Test
    void 일반_전이맵에서_가능한_전이라도_리뷰_액션으로는_수행할_수_없다() {
        // 일반 전이 맵은 REVIEW → ARCHIVED 를 허용하지만 리뷰 액션에는 해당 전이가 없다.
        assertTrue(CmsConst.ContentStatus.isAllowedTransition(
                CmsConst.ContentStatus.REVIEW, CmsConst.ContentStatus.ARCHIVED));

        assertThrows(
                CmException.class,
                () -> CmsContentGuard.assertReviewActionAllowed(
                        CmsConst.ReviewType.REJECT, CmsConst.ContentStatus.ARCHIVED));
    }

    @Test
    void 알_수_없는_리뷰_액션은_거부한다() {
        CmException exception = assertThrows(
                CmException.class,
                () -> CmsContentGuard.assertReviewActionAllowed("UNKNOWN", CmsConst.ContentStatus.DRAFT));
        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());

        assertThrows(
                CmException.class, () -> CmsContentGuard.assertReviewActionAllowed(null, CmsConst.ContentStatus.DRAFT));
    }

    @Test
    void 리뷰_액션_규칙_맵은_일반_전이맵과_별개다() {
        assertEquals(3, CmsConst.ReviewType.RULES.size());

        assertEquals(
                CmsConst.ContentStatus.DRAFT,
                CmsConst.ReviewType.ruleOf(CmsConst.ReviewType.SUBMIT).requiredFromStatus());
        assertEquals(
                CmsConst.ContentStatus.REVIEW,
                CmsConst.ReviewType.ruleOf(CmsConst.ReviewType.SUBMIT).toStatus());
        assertFalse(CmsConst.ReviewType.ruleOf(CmsConst.ReviewType.SUBMIT).publishLiveRevision());

        assertEquals(
                CmsConst.ContentStatus.REVIEW,
                CmsConst.ReviewType.ruleOf(CmsConst.ReviewType.APPROVE).requiredFromStatus());
        assertEquals(
                CmsConst.ContentStatus.PUBLISHED,
                CmsConst.ReviewType.ruleOf(CmsConst.ReviewType.APPROVE).toStatus());
        assertTrue(CmsConst.ReviewType.ruleOf(CmsConst.ReviewType.APPROVE).publishLiveRevision());

        assertEquals(
                CmsConst.ContentStatus.REVIEW,
                CmsConst.ReviewType.ruleOf(CmsConst.ReviewType.REJECT).requiredFromStatus());
        assertEquals(
                CmsConst.ContentStatus.DRAFT,
                CmsConst.ReviewType.ruleOf(CmsConst.ReviewType.REJECT).toStatus());
        assertFalse(CmsConst.ReviewType.ruleOf(CmsConst.ReviewType.REJECT).publishLiveRevision());
    }

    @Test
    void 작성자는_자기_콘텐츠를_승인하거나_반려할_수_없다() {
        CmsContent.DTO content =
                CmsContent.DTO.builder().ownerUserOid("owner-1").build();

        CmException exception = assertThrows(
                CmException.class,
                () -> CmsContentGuard.assertNotSelfReview(CmsConst.ReviewType.APPROVE, content, "owner-1"));
        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), exception.getErrorId());

        assertThrows(
                CmException.class,
                () -> CmsContentGuard.assertNotSelfReview(CmsConst.ReviewType.REJECT, content, "owner-1"));
    }

    @Test
    void 작성자는_자기_콘텐츠를_리뷰에_제출할_수_있다() {
        CmsContent.DTO content =
                CmsContent.DTO.builder().ownerUserOid("owner-1").build();

        CmsContentGuard.assertNotSelfReview(CmsConst.ReviewType.SUBMIT, content, "owner-1");
    }

    @Test
    void 다른_사용자는_콘텐츠를_승인하거나_반려할_수_있다() {
        CmsContent.DTO content =
                CmsContent.DTO.builder().ownerUserOid("owner-1").build();

        CmsContentGuard.assertNotSelfReview(CmsConst.ReviewType.APPROVE, content, "reviewer-1");
        CmsContentGuard.assertNotSelfReview(CmsConst.ReviewType.REJECT, content, "reviewer-1");
    }

    @Test
    void 반려에는_피드백이_필수다() {
        CmException exception = assertThrows(
                CmException.class, () -> CmsContentGuard.assertFeedbackRequired(CmsConst.ReviewType.REJECT, "  "));
        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());

        assertThrows(CmException.class, () -> CmsContentGuard.assertFeedbackRequired(CmsConst.ReviewType.REJECT, null));

        CmsContentGuard.assertFeedbackRequired(CmsConst.ReviewType.REJECT, "제목을 수정해 주십시오");
    }

    @Test
    void 제출과_승인에는_피드백이_필수가_아니다() {
        CmsContentGuard.assertFeedbackRequired(CmsConst.ReviewType.SUBMIT, null);
        CmsContentGuard.assertFeedbackRequired(CmsConst.ReviewType.APPROVE, null);
    }
}
