package com.nowone.share.inter;

import com.nowone.share.cmm.dto.ShareHistory;

/**
 * 이력의 대상 유형에 따라 업무 데이터 복원을 요청한다.
 */
public interface RollbackEventInterService {

    /**
     * 이력 저장 전에 복원 가능 여부를 검증하고 저장 성공 후 실행할 발행 작업을 반환한다.
     * 기존 발행 구현은 publish 호출을 지연한다. 대상별 검증이 필요한 구현은 이 메서드를 재정의한다.
     *
     * @param dto 원본 이력
     * @return 검증된 복원 요청을 발행하는 작업
     */
    default Runnable prepare(ShareHistory.DTO dto) {
        return () -> publish(dto);
    }

    /** 원본 이력으로 복원 이벤트를 발행한다. 기본 구현은 지원하지 않는 대상을 거부한다. */
    void publish(ShareHistory.DTO dto);
}
