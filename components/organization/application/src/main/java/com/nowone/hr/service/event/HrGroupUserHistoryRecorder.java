package com.nowone.hr.service.event;

import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 업무 커밋 뒤에도 남아 있는 기존 영속성 컨텍스트와 이력 저장을 분리한다. */
@Component
public class HrGroupUserHistoryRecorder implements HrGroupUserHistoryStore {

    private final ShareEventHistoryInterService shareEventHistoryInterService;

    public HrGroupUserHistoryRecorder(ShareEventHistoryInterService shareEventHistoryInterService) {
        this.shareEventHistoryInterService = shareEventHistoryInterService;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void save(ShareHistory.DTO history) {
        shareEventHistoryInterService.addEvent(history);
    }

    /** 실패한 트랜잭션과 분리된 조회로 동일 사건이 실제로 커밋됐는지 확인한다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public boolean isRecorded(ShareHistory.DTO history) {
        return shareEventHistoryInterService
                .listEvent(history.getTargetType(), history.getTargetOid(), history.getActionType())
                .stream()
                .anyMatch(row -> sameChange(history, row));
    }

    // 같은 신청에서 동일한 사용자에게 여러 건의 예약 무효화가 발생할 수 있다.
    private static boolean sameChange(ShareHistory.DTO expected, ShareHistory.DTO row) {
        return expected.getOid().equals(row.getOid())
                && expected.getRequestId().equals(row.getRequestId())
                && Objects.equals(expected.getRequestSeq(), row.getRequestSeq())
                && Objects.equals(expected.getTargetType(), row.getTargetType())
                && Objects.equals(expected.getTargetOid(), row.getTargetOid())
                && Objects.equals(expected.getActionType(), row.getActionType())
                && Objects.equals(expected.getActorUserOid(), row.getActorUserOid())
                && Objects.equals(expected.getEventTime(), row.getEventTime())
                && Objects.equals(expected.getTargetKey1(), row.getTargetKey1())
                && Objects.equals(expected.getTargetKey2(), row.getTargetKey2())
                && Objects.equals(expected.getHistBefore(), row.getHistBefore())
                && Objects.equals(expected.getHistAfter(), row.getHistAfter())
                && Objects.equals(expected.getHistReason(), row.getHistReason());
    }
}
