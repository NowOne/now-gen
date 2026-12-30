package com.nowone.cm.sns.service;

public interface OauthSnsAuthService {

    /** 인증 시작 URL을 만든다. OIDC는 설정 완료 후 최초 호출에 discovery를 수행하며 nonce가 필수다. */
    String getAuthUrl(String state, String nonce);

    /** 공급자에 등록한 클라이언트 식별자를 반환한다. */
    String getClientId();

    /** 기존 연결 키에 사용하는 공급자 site 문자열을 반환한다. */
    String getSnsSite();

    /**
     * 인가 코드를 교환해 검증된 프로필을 반환한다. 호출자가 state의 단회 소비를 먼저 보장해야 한다.
     * OIDC는 신뢰 설정과 메타데이터가 허용한 서명·issuer·audience·만료·nonce·sub를 모두 검증하며
     * 미지원/비서명 토큰과 메타데이터/JWKS 누락은 인증 실패로 거부한다.
     */
    SnsUserInfo snsUserInfo(String code, String state, String nonce);
}
