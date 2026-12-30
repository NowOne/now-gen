package com.nowone.cms.service.util;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentRevision;

/**
 * 콘텐츠 도메인 규칙 검증 헬퍼.
 *
 * <p>상태 전이 기준은 {@code components/content/GLOSSARY.md} §5.2 와
 * {@link CmsConst.ContentStatus} 의 전이 맵을 따른다. 전이 맵은 자기 자신으로의 전이를 포함하지
 * 않으므로, 저장 후 상태를 {@code DRAFT} 로 내리는 규칙은 별도로 판정한다. 또한 전이 맵에 있는
 * {@code REVIEW → DRAFT}·{@code ARCHIVED → DRAFT} 는 전용 operation 의 전이이므로 일반 저장
 * 경로에서는 수행하지 않는다.</p>
 *
 * <p>이 클래스는 상태 기계 규칙만 판단한다. 저장·조회·트랜잭션 처리는 서비스 계층의 책임이며,
 * JPA Entity 나 Repository 를 직접 참조하지 않는다.</p>
 */
public final class CmsContentGuard {

    /** 리비전 본문 포맷 기본값. DBML 의 body_format 기본값과 같다. */
    public static final String DEFAULT_BODY_FORMAT = "HTML";

    private CmsContentGuard() {}

    /**
     * 현재 상태에서 새 작업(초안 작성)을 시작할 수 있는지 판정한다.
     *
     * <p>{@code components/content/GLOSSARY.md} §5.2 의 상태 전이표에 {@code REVIEW → DRAFT}(리뷰 반려)와
     * {@code ARCHIVED → DRAFT}(복구/재작성) 가 있지만, 두 전이는 각각 리뷰 이력과 복구 전용
     * operation 이 담당한다. 일반 저장 경로가 같은 전이를 수행하면 리뷰 이력 없이 리뷰가 취소되고
     * 보관 상태가 조용히 해제되므로, 저장 경로에서는 허용하지 않는다.</p>
     *
     * <p>{@code DRAFT} 는 계속 작업 중인 상태이므로 허용하고, {@code PUBLISHED} 는 새 작업으로
     * 되돌아갈 수 있다.</p>
     *
     * @param currentStatus 현재 콘텐츠 상태
     * @return 새 작업을 시작할 수 있으면 true
     */
    public static boolean canStartNewDraft(String currentStatus) {
        if (CmsConst.ContentStatus.DRAFT.equals(currentStatus)) {
            return true;
        }

        return CmsConst.ContentStatus.PUBLISHED.equals(currentStatus);
    }

    /**
     * 현재 상태에서 서비스중 리비전 게시로 전이할 수 있는지 판정한다.
     *
     * @param currentStatus 현재 콘텐츠 상태
     * @return 게시 전이가 허용되면 true
     */
    public static boolean canPublish(String currentStatus) {
        return CmsConst.ContentStatus.isAllowedTransition(currentStatus, CmsConst.ContentStatus.PUBLISHED);
    }

    /**
     * 저장 전후의 서비스중 리비전 포인터가 바뀌지 않았는지 검사한다.
     *
     * <p>일반 저장 경로는 {@code live_rev_oid} 를 변경할 수 없다. 서비스중 리비전 변경은 발행
     * 전환 전용 operation 만 담당한다.</p>
     *
     * @param beforeLiveRevOid 저장 전 서비스중 리비전 OID
     * @param afterLiveRevOid 저장 후 서비스중 리비전 OID
     */
    public static void assertLivePointerUnchanged(String beforeLiveRevOid, String afterLiveRevOid) {
        boolean same = beforeLiveRevOid == null ? afterLiveRevOid == null : beforeLiveRevOid.equals(afterLiveRevOid);

        if (!same) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"liveRevOid"});
        }
    }

    /**
     * 저장 명령의 필수 값과 서버 소유 값을 검증한다.
     *
     * <p>회사와 사용자 정보는 서버 소유 값이므로 비어 있으면 안 된다. 콘텐츠 타입·제목과 본문은
     * DBML 의 NOT NULL 컬럼에 대응한다.</p>
     *
     * <p>{@code now_cms_cnt_rev} 의 {@code cnt_body} 가 NOT NULL 이므로 본문은 항상 필요하다.
     * 리비전 없이 콘텐츠만 저장하는 상태는 존재하지 않는다.</p>
     *
     * @param command 저장 명령
     */
    public static void validateSaveCommand(CmsContent.DTO command) {
        if (command == null) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"content"});
        }

        if (StringCheck.isEmpty(command.getOwnerUserOid(), true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"ownerUserOid"});
        }

        // 회사는 스키마로 구분하므로 DTO 의 회사 값은 저장·검증 대상이 아니다.
        // compOid 는 호환 필드로만 남겨 두고 비어 있어도 저장을 막지 않는다.

        if (StringCheck.isEmpty(command.getCntType(), true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntType"});
        }

        if (StringCheck.isEmpty(command.getCntTitle(), true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntTitle"});
        }

        if (StringCheck.isEmpty(command.getCntBody(), true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntBody"});
        }
    }

    /**
     * 최초 저장 대상이 아직 식별되지 않았는지 검사한다.
     *
     * <p>최초 저장은 서버가 콘텐츠 OID 를 발급해야 하므로, 요청에 콘텐츠 OID 가 있으면 안 된다.</p>
     *
     * @param oid 요청이 제시한 콘텐츠 OID
     */
    public static void assertNewContent(String oid) {
        if (!StringCheck.isEmpty(oid, true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"oid"});
        }
    }

    /**
     * 수정 대상이 식별되었는지 검사한다.
     *
     * @param oid 요청이 제시한 콘텐츠 OID
     */
    public static void assertExistingContent(String oid) {
        if (StringCheck.isEmpty(oid, true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"oid"});
        }
    }

    /**
     * 콘텐츠의 존재를 검사한다.
     *
     * <p>테넌트 격리는 Schema-per-Tenant 으로 처리하므로, 같은 스키마 안의 콘텐츠는 같은 회사
     * 소유다. 따라서 DTO 의 회사 값은 소유권 비교에 사용하지 않는다.</p>
     *
     * @param content 대상 콘텐츠
     */
    public static void assertOwned(CmsContent.DTO content) {
        if (content == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
    }

    /**
     * 게시판 글(포스팅)인지 검사한다.
     *
     * <p>즉시 발행(자기리뷰 금지 우회)과 게시판 매핑은 {@code cnt_type=POST} 인 콘텐츠에만
     * 적용된다. 게시판의 글은 쓴 사람이 바로 보일 수 있는 것이 정상이지만, 공식 콘텐츠는
     * 리뷰를 거쳐야 한다.</p>
     *
     * @param content 대상 콘텐츠
     * @throws CmException 콘텐츠 유형이 게시판 글이 아닌 경우
     */
    public static void assertPostContent(CmsContent.DTO content) {
        if (content == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        if (!CmsConst.ContentType.POST.equals(content.getCntType())) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntType"});
        }
    }

    /**
     * 콘텐츠가 편집 가능한 상태인지 검사한다.
     *
     * <p>논리 삭제된 콘텐츠, 보관 상태 콘텐츠, 리뷰 중인 콘텐츠는 일반 저장 경로에서 수정할 수
     * 없다. REVIEW → DRAFT 는 리뷰 반려 전용 operation, ARCHIVED → DRAFT 는 복구 전용 operation
     * 이 담당한다.</p>
     *
     * @param content 대상 콘텐츠
     */
    public static void assertEditable(CmsContent.DTO content) {
        if (content == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        if (!CmConst.ItemStatus.ENABLED.equals(content.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }

        if (!canStartNewDraft(content.getCntStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"cntStatus"});
        }
    }

    /**
     * 편집 시작 시점의 작업중 리비전과 현재 작업중 리비전이 같은지 검사한다.
     *
     * @param expectedDraftRevOid 편집 시작 시점의 작업중 리비전 OID
     * @param currentDraftRevOid 현재 작업중 리비전 OID
     */
    public static void assertDraftUnchanged(String expectedDraftRevOid, String currentDraftRevOid) {
        boolean same = expectedDraftRevOid == null
                ? currentDraftRevOid == null
                : expectedDraftRevOid.equals(currentDraftRevOid);

        if (!same) {
            throw new CmException("draftRevisionConflict", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {
                expectedDraftRevOid, currentDraftRevOid
            });
        }
    }

    /**
     * 리비전이 대상 콘텐츠의 소속인지 검사한다.
     *
     * @param revision 대상 리비전
     * @param cntOid 대상 콘텐츠 OID
     */
    public static void assertRevisionBelongsTo(CmsContentRevision.DTO revision, String cntOid) {
        if (revision == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        if (!cntOid.equals(revision.getCntOid())) {
            throw new CmException(CmErrorCode.ACCESS_DENIED, new String[] {"cntOid"});
        }
    }

    /**
     * 리뷰 액션의 필요 이전 상태와 현재 상태가 일치하는지 검사한다.
     *
     * <p>리뷰 액션은 일반 전이 맵({@link CmsConst.ContentStatus#ALLOWED_TRANSITIONS})보다 엄격한 규칙을
     * 가진다. 일반 맵에서 가능한 전이라도 리뷰 행위로는 수행할 수 없는 상태가 있다. 예를 들어
     * {@code REVIEW → ARCHIVED} 는 일반 맵에 있지만 리뷰 액션으로는 수행할 수 없다.</p>
     *
     * <p>이 검사는 콘텐츠 행을 잠근 뒤 수행해야 한다. 잠그지 않고 읽으면 동시 리뷰 요청이 모두 통과해
     * 이력이 중복으로 생길 수 있다.</p>
     *
     * @param reviewType 리뷰 액션 타입
     * @param currentStatus 현재 콘텐츠 상태
     */
    public static void assertReviewActionAllowed(String reviewType, String currentStatus) {
        CmsConst.ReviewType.Rule rule = CmsConst.ReviewType.ruleOf(reviewType);

        if (rule == null) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"reviewType"});
        }

        if (!rule.requiredFromStatus().equals(currentStatus)) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"cntStatus"});
        }
    }

    /**
     * 리뷰어가 콘텐츠 작성자와 같은지 검사한다.
     *
     * <p>작성자가 자기 콘텐츠를 승인하거나 반려하는 것을 금지한다. {@code SUBMIT} 은 작성자 본인이
     * 수행하므로 허용한다.</p>
     *
     * @param reviewType 리뷰 액션 타입
     * @param content 대상 콘텐츠
     * @param reviewerOid 리뷰 처리자 OID
     */
    public static void assertNotSelfReview(String reviewType, CmsContent.DTO content, String reviewerOid) {
        if (content == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        if (!CmsConst.ReviewType.requiresIndependentReviewer(reviewType)) {
            return;
        }

        if (reviewerOid != null && reviewerOid.equals(content.getOwnerUserOid())) {
            throw new CmException(CmErrorCode.ACCESS_DENIED, new String[] {"reviewerOid"});
        }
    }

    /**
     * 리뷰 액션이 요구하는 피드백이 있는지 검사한다.
     *
     * <p>{@code REJECT} 는 반려 사유를 반드시 남겨야 한다.</p>
     *
     * @param reviewType 리뷰 액션 타입
     * @param feedback 리뷰 피드백
     */
    public static void assertFeedbackRequired(String reviewType, String feedback) {
        if (!CmsConst.ReviewType.requiresFeedback(reviewType)) {
            return;
        }

        if (StringCheck.isEmpty(feedback)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"feedback"});
        }
    }
}
