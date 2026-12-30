package com.nowone.cm.token.jwt;

import java.security.PublicKey;
import java.util.Map;

public interface JwkGenerator {

    /**
     * 공개키만 독립적인 JWK 맵으로 변환한다. 반환 맵을 변경해도 다른 호출 결과에 영향을 주지 않는다.
     * 이 변환은 JWS 사용 적합성이나 신뢰를 보증하지 않는다.
     * @param publicKey 변환할 공개키. null이면 null을 반환한다.
     * @param kid 선택적 키 식별자
     * @param use 선택적 사용 목적
     * @param alg 선택적 알고리즘. AKP는 실제 키 세트로 정규화하며 불일치를 거부한다.
     * @return 공개 파라미터와 제공된 메타데이터를 포함하는 새 맵
     */
    Map<String, String> toJwk(PublicKey publicKey, String kid, String use, String alg);

    /**
     * JWK 공개 파라미터를 검증하고 공개키를 복원한다.
     * EC의 d와 AKP의 priv는 값이 null이어도 존재 자체를 거부한다.
     * @param map 공개키 JWK. 필수값과 키 종류가 일치해야 한다.
     * @return 복원된 공개키
     */
    public PublicKey toPublicKey(Map<String, String> map);
}
