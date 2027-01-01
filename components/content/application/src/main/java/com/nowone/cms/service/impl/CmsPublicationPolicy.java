package com.nowone.cms.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.constant.CmsConst.ContentStatus;
import com.nowone.cms.cmm.constant.CmsConst.ContentType;
import com.nowone.cms.cmm.constant.CmsConst.PubStatus;
import com.nowone.cms.cmm.constant.CmsConst.ReviewType;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.service.util.CmsContentGuard;
import com.nowone.cms.service.util.CmsPubEventGuard;

/** 검토부터 공개까지의 결정만 담당한다. 잠금, 이력 저장과 이벤트 발행은 호출한 트랜잭션에 남긴다. */
final class CmsPublicationPolicy {
    private CmsPublicationPolicy() {}

    sealed interface ReviewDecision permits ChangeStatus, UpdateSchedule, Publish {}

    record ChangeStatus(String status) implements ReviewDecision {}

    record UpdateSchedule(String scheduleStatus, String contentStatus) implements ReviewDecision {}

    record Publish(String revision) implements ReviewDecision {}

    /** 검토 권한과 상태를 확인한 뒤, 예약이 있으면 검토한 버전의 예약만 변경한다. */
    static ReviewDecision review(String action, String draft, CmsContentPubEvent.DTO schedule) {
        ReviewType.Rule rule = ReviewType.ruleOf(action);
        if (schedule != null) {
            if (!PubStatus.WAITING.equals(schedule.getPubStatus())
                    || !schedule.getRevOid().equals(draft)) {
                throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"activeSchedule"});
            }
            if (!ReviewType.SUBMIT.equals(action)) {
                // 예약 승인은 공개본을 바꾸지 않는다. 이후 편집은 예약 버전과 독립적이다.
                return new UpdateSchedule(
                        rule.publishLiveRevision() ? PubStatus.APPROVED : PubStatus.CANCELED, ContentStatus.DRAFT);
            }
        }
        if (!rule.publishLiveRevision()) return new ChangeStatus(rule.toStatus());
        if (StringCheck.isEmpty(draft, true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"draftRevOid"});
        }
        return new Publish(draft);
    }

    static String initialStatus(String type) {
        return ContentType.POST.equals(type) ? PubStatus.SCHEDULED : PubStatus.WAITING;
    }

    /** 구버전 공식 문서의 SCHEDULED에는 승인 근거가 없다. */
    static boolean needsApproval(String type, String status) {
        return !ContentType.POST.equals(type) && PubStatus.SCHEDULED.equals(status);
    }

    static boolean canClaim(String type, CmsContentPubEvent.DTO event, long now) {
        String ready = ContentType.POST.equals(type) ? PubStatus.SCHEDULED : PubStatus.APPROVED;
        return ready.equals(event.getPubStatus()) && due(event, now);
    }

    private static boolean due(CmsContentPubEvent.DTO event, long now) {
        return event.getScheduledTime() == null || event.getScheduledTime() <= now;
    }

    /** 선점 후 다시 잠근 콘텐츠에서 실행 가능 여부를 검사한다. 이후 편집한 초안은 발행 대상이 아니다. */
    static String revisionToPublish(CmsContent.DTO content, CmsContentPubEvent.DTO event, long now) {
        boolean review = ContentStatus.REVIEW.equals(content.getCntStatus());
        boolean scheduledDraft = ContentStatus.DRAFT.equals(content.getCntStatus()) && event.getScheduledTime() != null;
        if (!due(event, now) || !(review || scheduledDraft)) {
            throw CmsPubEventGuard.error(CmsConst.PubEventError.CONTENT_STATUS_INVALID);
        }
        return event.getRevOid();
    }

    /** 직접 발행 호출도 선점 상태와 예약 버전을 우회할 수 없도록 공개본 변경 직전에 검사한다. */
    static void checkPublication(CmsContent.DTO content, CmsContentPubEvent.DTO active, String revision, long now) {
        String running = ContentType.POST.equals(content.getCntType()) ? PubStatus.RUNNING : PubStatus.APPROVED_RUNNING;
        boolean scheduled = active != null
                && running.equals(active.getPubStatus())
                && revision != null
                && revision.equals(active.getRevOid())
                && due(active, now);
        if (!CmConst.ItemStatus.ENABLED.equals(content.getItemStatus())
                || (active != null && !scheduled)
                || (!CmsContentGuard.canPublish(content.getCntStatus())
                        && !(scheduled && ContentStatus.DRAFT.equals(content.getCntStatus())))) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"cntStatus"});
        }
    }
}
