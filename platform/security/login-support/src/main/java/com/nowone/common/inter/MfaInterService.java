package com.nowone.common.inter;

/** 추가 인증을 요청하는 공통 계약이다. 사용 여부와 보호 동작의 실행은 호출자가 결정한다. */
@FunctionalInterface
public interface MfaInterService {
    /** 제공자가 없는 구성에서 사용할 기본 응답이다. */
    MfaInterService UNAVAILABLE = request -> MfaResult.UNAVAILABLE;

    /** 요청한 회사·사용자·작업의 결과를 반환한다. 필수 인증은 SUCCESS일 때만 통과한다. */
    MfaResult request(MfaRequest request);
}
