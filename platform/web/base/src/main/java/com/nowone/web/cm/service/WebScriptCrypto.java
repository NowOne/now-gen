package com.nowone.web.cm.service;

import com.nowone.cm.crypto.key.CmKeyBundle;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Map;

/**
 * 브라우저 필드의 암호화와 복호화를 처리한다.
 * 이 계약은 필드 암호화의 사용을 강제하지 않는다. 보호가 필요한 입력의 허용 여부는 소비자가 결정하며,
 * 필드 암호화는 TLS 전송 보호를 대체하지 않는다.
 */
public interface WebScriptCrypto {

    /**
     * 공개키와 개인키를 생성한다.
     * @return 생성한 키 쌍
     */
    KeyPair generateKeyPair();

    /**
     * 공개키로 암호화하며 처리 결과와 무관하게 전달받은 원본 배열을 소거한다.
     * @param sourceBytes 처리 후 재사용하지 않을 평문 배열
     * @param publicKey 암호화에 사용할 공개키
     * @return Base64로 인코딩된 암호문 바이트
     */
    byte[] encryptPKI(byte[] sourceBytes, PublicKey publicKey);

    /**
     * 암호문을 개인키로 복호화한다.
     * @param encMst Base64 인코딩된 암호문
     * @param privateKey 복호화에 사용할 개인키
     * @return 사용 뒤 호출자가 정리할 평문 바이트
     */
    byte[] decryptPKI(String encMst, PrivateKey privateKey);

    /**
     * 대칭키로 암호화하며 처리 결과와 무관하게 전달받은 원본 배열을 소거한다.
     * @param sourceByte 처리 후 재사용하지 않을 평문 배열
     * @param keyBundle 호출자가 수명을 관리하는 키 번들
     * @return 암호문 바이트
     */
    byte[] encrypt(byte[] sourceByte, CmKeyBundle keyBundle);

    /**
     * 지원하는 형식의 대칭키 암호문을 복호화한다.
     * @param encMsg 복호화할 필드 암호문
     * @param keyBundle 호출자가 수명을 관리하는 키 번들
     * @return 사용 뒤 호출자가 정리할 평문 바이트
     */
    byte[] decrypt(String encMsg, CmKeyBundle keyBundle);

    /**
     * 필드 맵을 복호화한다. 맵이나 암호화된 키가 비어 있거나 개인키가 없으면 빈 맵을 반환한다.
     * 복호화 실패는 빈 맵으로 변환하지 않으며, 빈 맵 자체가 인증 성공을 뜻하지 않는다.
     * @param encMap 복호화할 필드 맵
     * @param symKeyEnc 암호화된 세션 키 정보
     * @param privateKey 세션 키 복호화에 사용할 개인키
     * @return 복호화된 값의 맵. 평문 배열은 사용 뒤 호출자가 정리한다.
     */
    Map<String, byte[]> decryptMap(Map<String, String> encMap, String symKeyEnc, PrivateKey privateKey);

    /**
     * 호출자가 관리하는 키 번들로 비어 있지 않은 값만 복호화한다.
     * @param encMap 복호화할 필드 맵
     * @param keyBundle 호출자가 수명을 관리하는 키 번들
     * @return 복호화된 값의 맵. 평문 배열은 사용 뒤 호출자가 정리한다.
     */
    Map<String, byte[]> decryptMap(Map<String, String> encMap, CmKeyBundle keyBundle);

    /**
     * 암호화된 대칭키를 복원하고 클라이언트 시각의 최대 경과 시간을 검사한다.
     * 기본 구현은 60초 경과 검사만 수행하며 미래 시각 제한이나 단회성은 보장하지 않는다.
     * @param encMsg 암호화된 세션 키 정보
     * @param privateKey 세션 키 복호화에 사용할 개인키
     * @return 사용 뒤 호출자가 정리할 대칭키 번들
     */
    CmKeyBundle getKeyBundle(String encMsg, PrivateKey privateKey);
}
