package com.nowone.cm.crypto.service;

import com.nowone.cm.constant.EncodeType;

/**
 * 어플리케이션 DEK를 이용한 암호화 복호화
 */
public interface StaticKeyCryptor {

    /**
     * 평문 바이트를 암호화해 구분자로 암호문과 IV를 연결한 문자열을 반환한다.
     * 기본 구현의 기본 형식은 {@code encMsg:iv}다. 기본 구현의 사용자 지정 구분자는
     * 콜론 및 {@code + / = - _}를 제외한 가시 ASCII 문장부호 한 개 이상이며,
     * 이 설정에서는 HEX, BASE64, BASE64URL만 지원한다.
     * GCM은 매 작업마다 생성한 12바이트 IV를 사용하고 같은 값을 결과에 넣는다.
     * @param msgBytes 평문 바이트
     * @param encodeType 암호문 및 IV의 문자열 인코딩
     * @return 암호문과 IV를 연결한 문자열
     */
    String encrypt(byte[] msgBytes, EncodeType encodeType);

    /**
     * 바이트를 암호화한다. GCM에서 호출자는 키별로 재사용하지 않는 12바이트 IV를 명시해야 하며,
     * 누락 시 등록 IV를 사용하지 않는다.
     * @param msgBytes
     * @param ivBytes
     * @return
     */
    byte[] encrypt(byte[] msgBytes, byte[] ivBytes);

    /**
     * 암호화된 바이트를 복호화한다. 레거시 읽기의 null IV만 등록 IV로 대체하며,
     * GCM에서 명시적으로 빈 IV는 허용하지 않는다.
     * @param encMsgBytes
     * @param ivBytes
     * @return
     */
    byte[] decrypt(byte[] encMsgBytes, byte[] ivBytes);

    /**
     * 암호문과 IV가 들어 있는 문자열을 복호화한다. 기본 구현은 기록에 사용한 구분자를
     * 그대로 해석하며, 사용자 지정 구분자는 HEX, BASE64, BASE64URL만 지원한다.
     * 기존 {@code encMsg:iv} 자료는 콜론을 사용하는 기본 리더로 읽어야 한다.
     * GCM은 IV 필드가 없는 레거시 입력에만 등록 IV를 사용하며, 빈 필드나 인증 실패 시 재시도하지 않는다.
     * @param encMsgStr 암호문과 선택적 IV가 들어 있는 문자열
     * @param encodeType 암호문 및 IV의 문자열 인코딩
     * @return 복호화한 평문 바이트
     */
    byte[] decrypt(String encMsgStr, EncodeType encodeType);

    /**
     * 내부를 정리한다.
     */
    void clear();
}
