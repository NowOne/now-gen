package com.nowone.hr.service.event;

import com.nowone.share.cmm.dto.ShareHistory;

/** 소속 이력의 커밋과 확인 조회를 서로 분리하는 저장 계약. */
public interface HrGroupUserHistoryStore {
    /** 업무 트랜잭션과 분리하여 전달받은 이력 한 건을 저장한다. */
    void save(ShareHistory.DTO history);

    /** 응답 유실 시 새 트랜잭션으로 동일 사건이 실제 반영됐는지 확인한다. */
    boolean isRecorded(ShareHistory.DTO history);
}
