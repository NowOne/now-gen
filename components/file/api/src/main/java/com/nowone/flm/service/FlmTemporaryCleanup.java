package com.nowone.flm.service;

/** 회사별 실행 문맥에서 호출하는 임시 첨부 보존 정책이다. */
public interface FlmTemporaryCleanup {
    /** 기준 시각 이전의 미확정 첨부를 제한 건수만 정리하고 완료한 파일 수를 반환한다. */
    int expireBefore(long cutoff, int limit);
}
