package com.nowone.cm.passwd.impl;

import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.passwd.abst.AbstractPasswordEncoder;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.ClrUtil;

/**
 * 별도 salt를 사용하는 PBKDF2 비밀번호 인코더다. 기본 설정은 PBKDF2-HMAC-SHA512,
 * 반복 600,000회, 파생 키 256비트다.
 *
 * <p>salt는 Base64URL 문자열로 전달하며 일반 인코더처럼 비밀번호 앞에 붙이지 않는다.
 * 저장값은 파생 키의 패딩 없는 Base64URL 표현이다. 검증 시에는 인코딩할 때와 동일한
 * 알고리즘, 키 길이, 반복 횟수 및 salt를 사용해야 한다.
 *
 * <p>{@link java.nio.CharBuffer}는 현재 위치부터 한계 직전까지만 읽고 내용과 커서를 보존한다.
 * 인코더는 자신의 임시 복사본을 지우며 호출자 입력의 소거는 호출자가 맡는다.
 */
public class PBKDF2PasswordEncoder extends AbstractPasswordEncoder {

    /** 키 유도에 사용하는 PBKDF2 알고리즘 이름. */
    protected final String algorithm;

    /** 파생 키의 길이(비트). */
    protected final int keyLength;

    /** 키 유도 반복 횟수. */
    protected final int repeatCount;

    /**
     * PBKDF2-HMAC-SHA512, 256비트 키, 600,000회 반복을 사용한다.
     *
     * @param cryptoService 키 유도를 수행하는 암호 서비스
     * @throws IllegalArgumentException 암호 서비스가 {@code null}인 경우
     */
    public PBKDF2PasswordEncoder(CryptoService cryptoService) {
        this(cryptoService, "PBKDF2WithHmacSHA512", 256, 600000);
    }

    /**
     * 명시된 PBKDF2 설정을 사용한다.
     *
     * @param cryptoService 키 유도를 수행하는 암호 서비스
     * @param algorithm {@code PBKDF2WithHmacSHA1}, {@code PBKDF2WithHmacSHA256},
     *     {@code PBKDF2WithHmacSHA512} 중 하나. 이름의 대소문자는 구분하지 않는다.
     * @param keyLength 비트 단위 파생 키 길이. 양의 8의 배수여야 한다.
     * @param repeatCount 키 유도 반복 횟수. 양수여야 한다.
     * @throws IllegalArgumentException 암호 서비스가 없거나 알고리즘, 키 길이, 반복 횟수가 유효하지 않은 경우
     */
    public PBKDF2PasswordEncoder(CryptoService cryptoService, String algorithm, int keyLength, int repeatCount) {
        super(cryptoService);
        if (cryptoService == null) {
            throw new IllegalArgumentException("cryptoService must not be null");
        }
        // 공통 암호 서비스의 PBKDF2 매핑만 지원한다. JCA와 같이 이름의 대소문자는 구분하지 않는다.
        if (!"PBKDF2WithHmacSHA1".equalsIgnoreCase(algorithm)
                && !"PBKDF2WithHmacSHA256".equalsIgnoreCase(algorithm)
                && !"PBKDF2WithHmacSHA512".equalsIgnoreCase(algorithm)) {
            throw new IllegalArgumentException("Unsupported PBKDF2 algorithm: " + algorithm);
        }
        if (keyLength <= 0 || keyLength % Byte.SIZE != 0) {
            throw new IllegalArgumentException("keyLength must be a positive multiple of 8 bits");
        }
        if (repeatCount <= 0) {
            throw new IllegalArgumentException("repeatCount must be positive");
        }
        this.algorithm = algorithm;
        this.keyLength = keyLength;
        this.repeatCount = repeatCount;
    }

    /**
     * 키 유도에 설정된 PBKDF2 알고리즘의 이름을 조회한다.
     *
     * @return 생성자에서 설정한 PBKDF2 알고리즘 이름
     */
    @Override
    protected String getAlgorithm() {
        return algorithm;
    }

    /**
     * Base64URL salt를 키 유도에 전달할 바이트 배열로 디코딩한다.
     *
     * @param salt 디코딩할 Base64URL salt
     * @return 디코딩된 salt 바이트 배열
     * @throws IllegalArgumentException Base64URL 형식이 잘못된 경우
     */
    protected byte[] saltToBytes(String salt) {
        return Base64Util.decodeUrl(salt);
    }

    /**
     * 파생 키를 패딩 없는 정규 Base64URL 저장값으로 변환한다.
     *
     * @param result 키 유도 결과
     * @return 비밀번호 검증에서 사용할 Base64URL 저장값
     */
    protected String resultToStr(byte[] result) {
        return Base64Util.toBase64Url(result);
    }

    /**
     * 호출자의 원본 입력을 소거하지 않는다. 상속된 salt 결합 헬퍼를 직접 호출할 때도 원본을 보존한다.
     *
     * @param input 호출자가 소거를 관리하는 원본 입력
     */
    @Override
    protected void clearInputBuffer(CharSequence input) {}

    /**
     * salt 없이 PBKDF2 인코딩을 지원하지 않는다.
     *
     * @param rawPassword salt 없이 인코딩할 수 없는 원본 비밀번호
     * @return 반환하지 않는다
     * @throws UnsupportedOperationException 항상 발생한다. {@link #encode(CharSequence, String)}을 사용한다.
     */
    @Override
    public String encode(CharSequence rawPassword) {
        throw new UnsupportedOperationException(
                "PBKDF2PasswordEncoder requires a salt. Use encode(CharSequence, String) instead.");
    }

    /**
     * 원본 비밀번호와 별도 salt로 PBKDF2 파생 키를 계산한다.
     *
     * <p>호출자 버퍼는 보존한다. 예상하지 못한 암호 서비스 오류는 호출자에게 전파한다.
     *
     * @param rawPassword 키를 유도할 원본 비밀번호. {@code null}일 수 없다.
     * @param salt 비어 있지 않은 바이트 배열로 디코딩되는 Base64URL salt
     * @return 파생 키의 패딩 없는 Base64URL 저장 표현
     * @throws IllegalArgumentException 원본 비밀번호가 없거나 salt가 없거나 잘못된 경우
     */
    @Override
    public String encode(CharSequence rawPassword, String salt) {
        if (rawPassword == null) {
            throw new IllegalArgumentException("rawPassword must not be null");
        }
        byte[] saltBytes = decodeSalt(salt);
        try {
            return hash(rawPassword, saltBytes);
        } finally {
            ClrUtil.clear(saltBytes);
        }
    }

    private String hash(CharSequence rawPassword, byte[] saltBytes) {
        char[] passForPbkdf2 = toCharArray(rawPassword);
        CryptoResult passResult = null;
        byte[] derivedKey = null;
        try {
            passResult = cryptoService.hashPBKDF2(algorithm, passForPbkdf2, saltBytes, keyLength, repeatCount);
            derivedKey = passResult.getResult();
            return resultToStr(derivedKey);
        } finally {
            ClrUtil.clear(passForPbkdf2);
            ClrUtil.clear(derivedKey);
            if (passResult != null) {
                passResult.clear();
            }
        }
    }

    private byte[] decodeSalt(String salt) {
        if (salt == null || salt.isEmpty()) {
            throw new IllegalArgumentException("salt must not be null or empty");
        }
        byte[] saltBytes = saltToBytes(salt);
        if (saltBytes == null || saltBytes.length == 0) {
            throw new IllegalArgumentException("salt must contain at least one byte");
        }
        return saltBytes;
    }

    /**
     * salt가 없으므로 PBKDF2 계산을 수행하지 않고 검증을 거부한다.
     *
     * @param rawPassword 검증 대상 원본 비밀번호
     * @param encodedPassword 비교할 저장값
     * @return 항상 {@code false}
     */
    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        return false;
    }

    /**
     * 별도 salt로 계산한 파생 키와 패딩 없는 정규 Base64URL 저장값을 비교한다.
     *
     * <p>원본 비밀번호가 없거나 salt·저장값이 누락되거나 형식이 잘못되면 거부한다.
     * 호출자 버퍼를 보존하며 예상하지 못한 암호 서비스 오류는 호출자에게 전파한다.
     *
     * @param rawPassword 검증 대상 원본 비밀번호
     * @param salt 인코딩에 사용한 Base64URL salt
     * @param encodedPassword 비교할 정규 Base64URL 저장값
     * @return 일치하는 경우에만 {@code true}
     */
    @Override
    public boolean matches(CharSequence rawPassword, String salt, String encodedPassword) {
        if (rawPassword == null || !isCanonicalHash(encodedPassword)) {
            return false;
        }
        byte[] saltBytes;
        try {
            saltBytes = decodeSalt(salt);
        } catch (IllegalArgumentException e) {
            return false;
        }
        try {
            // 입력 해석 오류만 거부하고 키 유도 중 백엔드에서 난 예외는 전파한다.
            return constantTimeEquals(encodedPassword, hash(rawPassword, saltBytes));
        } finally {
            ClrUtil.clear(saltBytes);
        }
    }

    private boolean isCanonicalHash(String encodedPassword) {
        int keyBytes = keyLength / Byte.SIZE;
        long expectedLength = (keyLength + 5L) / 6;
        if (encodedPassword == null || encodedPassword.length() != expectedLength) {
            return false;
        }
        byte[] decoded = null;
        try {
            decoded = Base64Util.decodeUrl(encodedPassword);
            return decoded.length == keyBytes && Base64Util.toBase64Url(decoded).equals(encodedPassword);
        } catch (IllegalArgumentException e) {
            return false;
        } finally {
            ClrUtil.clear(decoded);
        }
    }
}
