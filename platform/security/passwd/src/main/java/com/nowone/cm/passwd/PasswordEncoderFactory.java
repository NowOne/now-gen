package com.nowone.cm.passwd;

public interface PasswordEncoderFactory {

    public static final String DEFAULT_ENCODER = "_DEFAULT_ENCODER_";

    /**
     * 요청 키에 등록된 인코더를 선택한다. 기본 키로 등록된 인코더가 유일한 경우에는 요청 키와 무관하게 반환한다.
     *
     * @param dto 인코더 키와 옵션을 담은 요청
     * @return 선택된 비밀번호 인코더
     * @throws NullPointerException 요청이 {@code null}인 경우
     * @throws IllegalArgumentException 단일 기본 인코더 예외가 적용되지 않고 요청 키에 등록된 인코더가 없는 경우
     */
    IPasswordEncoder getPasswordEncoder(PwEncodeDTO dto);
}
