package com.nowone.flm.service;

import com.nowone.cm.data.retention.RetentionPolicy;
import java.util.List;

/** 회사별 실행 문맥에서 호출하는 임시 첨부 보존 정책이다. */
public interface FlmTemporaryCleanup {
    /** 만료 후보를 최대 limit건 확인하고 초안과 보존 명령을 제외한 파일별 모의 처리 목록만 반환한다. */
    List<RetentionPolicy.Target> previewRetention(RetentionPolicy policy, long at, int limit);

    /** 기준 시각 이전의 미확정 첨부를 제한 건수만 정리하고 완료한 파일 수를 반환한다. */
    int expireBefore(long cutoff, int limit);
}
