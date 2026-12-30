package com.nowone.cm.token.jwt;

import com.nowone.cm.token.jwt.dto.JwtToken;
import java.util.Map;

/**
 * 패딩 없는 Base64URL의 비어 있지 않은 세 세그먼트로 구성된 compact JWS를 처리한다.
 * 공백·패딩·일반 Base64 문자(+와 /)는 허용하지 않으며 헤더와 payload는 JSON 객체다.
 */
public interface JwtTokenGenerator {

    /**
     * 서명·시간을 검증하지 않은 Header 정보를 가져온다.
     * @param token compact JWS 원문
     * @return 미인증 헤더 객체
     * @throws com.nowone.cm.exception.CmException 토큰 형식 또는 헤더 JSON이 잘못되면 TOKEN_INVALID
     */
    Map<String, Object> getHeader(String token);

    /**
     * 서명·시간을 검증하지 않은 Payload 정보를 가져온다.
     * @param token compact JWS 원문
     * @return 미인증 payload 객체
     * @throws com.nowone.cm.exception.CmException 토큰 형식 또는 payload JSON이 잘못되면 TOKEN_INVALID
     */
    Map<String, Object> getPayload(String token);

    /**
     * 미검증 Header + Payload를 병합한다. 같은 키는 payload 값이 우선하며 인증 결과가 아니다.
     * @param token compact JWS 원문
     * @return 미인증 병합 객체
     * @throws com.nowone.cm.exception.CmException 토큰 형식 또는 두 JSON 객체가 잘못되면 TOKEN_INVALID
     */
    Map<String, Object> getData(String token);

    /**
     * 임의 payload를 RS256/384/512 또는 PS256/384/512로 서명한다.
     * exp 존재나 시간·업무 클레임의 적합성을 강제하지 않는다.
     * @param tokenInfo 서명 키·타입과 payload
     * @return 서명된 compact JWS
     */
    String generate(JwtToken.Token tokenInfo);

    /**
     * 보호 헤더의 서명 알고리즘이 호출자가 지정한 기대 서명 타입과 일치하는지 확인한 뒤 토큰을 검증한다.
     * 기대 타입 또는 보호 헤더 알고리즘이 없거나 일치하지 않으면 검증에 실패한다.
     * 잘못된 compact/JSON 형식과 서명은 false 또는 throwError 설정에 따라 TOKEN_INVALID로 거부한다.
     * 실제 암호 제공자의 장애는 검증 불일치로 변환하지 않고 전파한다.
     * exp는 payload에 필수이며 nbf는 payload에 있을 때만 검사한다. 두 값은 유한 JSON 숫자의
     * 초 단위 NumericDate로 signed Long 초 범위의 정수·소수를 허용한다. 수치 정밀도는
     * JsonUtil의 LONG_OR_DOUBLE 복원 수준이며 원문 JSON의 임의 정밀도를 보장하지 않는다.
     * 현재 시각은 밀리초 해상도로 한 번 읽고 허용 오차 0으로 비교한다.
     * now >= exp는 TOKEN_EXPIRED, now < nbf는 TOKEN_INVALID이며 nbf와 같으면 활성이다.
     * provider hash는 payload에 없을 때만 생략하고 null·비문자열은 TOKEN_INVALID다.
     * 문자열 hash의 불일치 또는 호출자 providerValue 부재는 TOKEN_PROVIDER_NOT_EQUAL이다.
     * 이 오류들도 throwError=false이면 false를 반환한다. 헤더 exp·nbf·hash는 검사 근거가 아니다.
     * iss/aud/iat의 업무 의미, replay 방지, 키 회전 및 노드 간 시계 동기화는 상위 책임이다.
     * @param checkInfo 토큰과 호출자의 기대 서명 설정
     * @return 검증 성공 여부
     * @throws IllegalArgumentException Check가 null이거나 지원 타입의 RSA 공개키 설정이 잘못된 경우
     */
    boolean validate(JwtToken.Check checkInfo);
}
