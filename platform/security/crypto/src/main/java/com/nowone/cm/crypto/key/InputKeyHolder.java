package com.nowone.cm.crypto.key;

import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.ByteUtil;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.StringFileUtil;
import java.io.File;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

/**
 * 외부에서 입력한 비밀번호를 해시로 변환하여 전역으로 관리한다.
 *
 * <p>원본 비밀번호는 저장하지 않으며 SHA-256 반복 해시 결과만 보관한다.
 *
 * <p>최초 1회만 초기화할 수 있으며 clear() 이후 재초기화할 수 없다.
 *
 * <p>Thread-safe.
 */
public final class InputKeyHolder {

    private static final InputKeyHolder INSTANCE = new InputKeyHolder();

    private static final int HASH_ITERATIONS = 1001;
    private static final int MIN_HASH_LENGTH = 22;

    private char[] hashChars;
    private boolean initialized;
    private boolean destroyed;

    private InputKeyHolder() {}

    public static InputKeyHolder getInstance() {
        return INSTANCE;
    }

    /**
     * SHA-256 반복 해시.
     *
     * @param input 입력 데이터
     * @param count 반복 횟수
     * @return 해시 결과
     */
    protected byte[] repeatSha256(byte[] input, int count) {
        if (input == null) throw new IllegalArgumentException("Input is null");
        if (count <= 0) throw new IllegalArgumentException("Invalid iteration count");

        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] result = input.clone();

            for (int i = 0; i < count; i++) {
                byte[] next = md.digest(result);
                Arrays.fill(result, (byte) 0);
                result = next;
            }

            return result;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    /**
     * 외부에서 생성한 해시 문자열로 최초 초기화.
     *
     * @param hashChar Base64URL 해시 문자열
     */
    public synchronized void setHashChar(char[] hashChar) {
        checkWritable();

        if (initialized) return;
        if (hashChar == null || hashChar.length < MIN_HASH_LENGTH) {
            throw new IllegalArgumentException("Invalid hashChar");
        }

        this.hashChars = hashChar.clone();
        this.initialized = true;
    }

    /**
     * 저장된 해시 문자열의 복사본 반환.
     *
     * <p>호출자는 사용 후 반환된 배열을 삭제해야 한다.
     */
    public synchronized char[] getHashChar() {
        checkInitialized();
        return hashChars.clone();
    }

    /**
     * 비밀번호를 SHA-256으로 변환하여 최초 초기화.
     *
     * <p>원본 비밀번호는 저장하지 않는다.
     *
     * @param password 원본 비밀번호
     */
    public synchronized void setPassword(char[] password) {
        checkWritable();

        if (initialized) return;
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Password is empty");
        }

        byte[] passwordBytes = null;
        byte[] hashBytes = null;

        try {
            passwordBytes = ByteUtil.charsToBytes(password);
            hashBytes = repeatSha256(passwordBytes, HASH_ITERATIONS);

            char[] chars = Base64Util.toBase64Url(hashBytes).toCharArray();

            if (chars.length < MIN_HASH_LENGTH) {
                Arrays.fill(chars, '\0');
                throw new IllegalStateException("Invalid hash result");
            }

            this.hashChars = chars;
            this.initialized = true;

        } finally {
            ClrUtil.clear(passwordBytes);
            ClrUtil.clear(hashBytes);
        }
    }

    /**
     * 파일에서 해시 문자열을 읽어 초기화.
     *
     * @param file 해시 파일
     */
    public void setHashChar(File file) {
        if (file == null) throw new IllegalArgumentException("File is null");

        char[] chars = StringFileUtil.readChar(file);

        try {
            setHashChar(chars);
        } finally {
            ClrUtil.clear(chars);
        }
    }

    /**
     * PBKDF2에서 사용할 비밀번호 반환.
     *
     * <p>기존 암호화 데이터와의 호환성을 위해
     * 기존 20문자 변환 방식을 유지한다.
     *
     * @return 변환된 비밀번호
     */
    public synchronized char[] getPassword() {
        checkInitialized();

        char[] newChar = new char[20];

        System.arraycopy(hashChars, 5, newChar, 0, 17);

        newChar[5] = '\u0024';
        newChar[17] = '\u0060';
        newChar[18] = '\u002F';
        newChar[19] = '\u007E';

        return newChar;
    }

    /**
     * 초기화 여부.
     */
    public synchronized boolean isInitialized() {
        return initialized && !destroyed;
    }

    /**
     * 초기화 가능 여부 확인.
     */
    private void checkWritable() {
        if (destroyed) {
            throw new IllegalStateException("InputKeyHolder destroyed");
        }
    }

    /**
     * 초기화 상태 확인.
     */
    private void checkInitialized() {
        if (!initialized || destroyed || hashChars == null) {
            throw new IllegalStateException("InputKeyHolder not available");
        }
    }

    /**
     * 저장된 해시 삭제.
     *
     * <p>삭제 후 재초기화할 수 없다.
     */
    public synchronized void clear() {
        if (destroyed) return;

        ClrUtil.clear(hashChars);

        hashChars = null;
        destroyed = true;
    }
}
