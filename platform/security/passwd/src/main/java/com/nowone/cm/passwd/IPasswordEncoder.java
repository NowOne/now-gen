package com.nowone.cm.passwd;

public interface IPasswordEncoder {

    /**
     * salt 없이 비밀번호를 저장 표현으로 변환한다.
     *
     * <p>{@link java.nio.CharBuffer}의 현재 위치부터 한계 직전까지만 읽고 위치·한계·마크를 보존한다.
     * 일반 해시 인코더는 쓰기 가능 버퍼의 해당 범위를 지운다. 읽기 전용 버퍼는 호출자가 관리한다.
     * {@code NONE} 모드의 salt 없는 변환은 버퍼를 지우지 않고 원문을 반환한다.
     *
     * @param rawPassword 원본 비밀번호
     * @return 인코딩된 저장값. 일반 인코더는 원본이 {@code null}이면 {@code null}을 반환한다.
     * @throws UnsupportedOperationException PBKDF2처럼 salt가 필수인 경우
     */
    String encode(CharSequence rawPassword);

    /**
     * salt와 함께 비밀번호를 저장 표현으로 변환한다.
     *
     * <p>일반 인코더는 문자열 salt를 앞에 붙이며, {@code null} salt는 사용하지 않는다.
     * PBKDF2는 Base64URL salt를 별도 입력으로 사용하며, 원본 버퍼를 지우지 않는다.
     * 버퍼의 논리 범위와 커서는 {@link #encode(CharSequence)}의 계약을 따르고, 변환용 임시 배열은 인코더가 지운다.
     *
     * @param rawPassword 원본 비밀번호
     * @param salt 일반 인코더의 문자열 접두사 또는 PBKDF2의 Base64URL salt
     * @return 인코딩된 저장값
     * @throws IllegalArgumentException PBKDF2에 원본이 없거나 salt가 비었거나 잘못된 형식인 경우
     */
    String encode(CharSequence rawPassword, String salt);

    /**
     * salt 없이 원본 비밀번호와 저장값을 비교한다.
     *
     * @param rawPassword 원본 비밀번호
     * @param encodedPassword 저장된 인코딩 값
     * @return 일치하면 {@code true}. 원본이나 저장값이 없거나, 저장값 형식이 잘못됐거나, salt가 필수이면 {@code false}.
     */
    boolean matches(CharSequence rawPassword, String encodedPassword);

    /**
     * 일반 인코더의 레거시 조합인 문자열 salt + 비밀번호를 반환한다. PBKDF2 계산에는 이 조합을 쓰지 않는다.
     * 문자열 salt가 있으면 일반 인코더는 쓰기 가능 원본 버퍼의 논리 범위를 지운다.
     * 호출자가 조합 결과를 직접 얻으면 사용 후 해당 결과의 소거를 관리한다.
     *
     * @param rawPassword 원본 비밀번호
     * @param salt 문자열 접두사. {@code null}이면 원본을 그대로 반환한다.
     * @return 조합된 비밀번호 또는 원본. 원본이 {@code null}이면 {@code null}.
     */
    CharSequence getSaltPassword(CharSequence rawPassword, String salt);

    /**
     * salt와 함께 원본 비밀번호와 저장값을 비교한다. 입력 버퍼의 소유권은 인코딩과 같다.
     * 필요한 입력이 없거나 저장값 또는 PBKDF2 salt 형식이 잘못되면 {@code false}를 반환한다.
     * 암호 서비스의 예상치 못한 오류는 검증 실패로 변환하지 않고 전파한다.
     *
     * @param rawPassword 원본 비밀번호
     * @param salt 선택적인 문자열 접두사 또는 필수 Base64URL salt
     * @param encodedPassword 저장된 인코딩 값. HEX만 대소문자를 무시하고 Base64 계열과 원문은 정확히 비교한다.
     * @return 일치할 때만 {@code true}
     */
    boolean matches(CharSequence rawPassword, String salt, String encodedPassword);
}
