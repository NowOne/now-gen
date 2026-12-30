package com.nowone.hr.service;

/** 회사별로 선택한 인증 수단이 새 값의 사용 가능 여부를 결정한다. */
@FunctionalInterface
public interface HrContactPolicy {
    enum Channel {
        EMAIL,
        MOBILE
    }

    enum Decision {
        UNVERIFIED,
        VERIFIED,
        REJECT
    }

    /**
     * 인증 필수 용도는 현재 회사·사용자·채널·새 값에 유효한 인증을 확인한 경우만 VERIFIED를 반환한다.
     * 인증 부재, 취소, 만료는 REJECT, 인증이 필요 없는 일반 용도는 UNVERIFIED를 반환한다.
     * 외부 전송을 수행하지 않으며 DB 기반 인증의 소진은 같은 트랜잭션에서 처리한다.
     */
    Decision assess(String userOid, Channel channel, String newValue, boolean previouslyVerified);
}
