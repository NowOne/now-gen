package com.nowone.cm.crypto.key;

import com.nowone.cm.util.ClrUtil;
import java.security.MessageDigest;
import java.security.spec.KeySpec;
import java.util.Arrays;
import java.util.Locale;
import javax.crypto.SecretKey;

/**
 * 표준 SecretKeySpec의 메모리 잔상 문제를 해결하기 위한 커스텀 키 클래스.
 * Destroyable을 엄격히 구현하여 사용 후 메모리 소각(Wiping)을 보장합니다.
 */
public class CmSecretKeySpec implements KeySpec, SecretKey {

    private static final long serialVersionUID = 1L;

    private byte[] key;
    private final String algorithm;
    private boolean destroyed = false;

    /**
     * @param keyBytes 키 데이터 (생성 후 외부에서 반드시 Arrays.fill() 처리 권장)
     * @param algorithm 암호화 알고리즘 (예: "AES")
     */
    public CmSecretKeySpec(byte[] key, String algorithm) {
        if (key == null || algorithm == null) {
            throw new IllegalArgumentException("Missing argument");
        }
        if (key.length == 0) {
            throw new IllegalArgumentException("Empty key");
        }
        this.key = key.clone();
        this.algorithm = algorithm;
    }

    @Override
    public String getAlgorithm() {
        checkDestroyed();
        return algorithm;
    }

    @Override
    public String getFormat() {
        return "RAW";
    }

    @Override
    public byte[] getEncoded() {
        checkDestroyed();
        // 내부 참조 유출을 막기 위해 복사본 반환
        return key.clone();
    }

    /**
     * 메모리에서 키 데이터를 물리적으로 제거합니다.
     */
    @Override
    public void destroy() {
        if (!destroyed) {
            if (key != null) {
                // 핵심: 가비지 컬렉터에 맡기지 않고 즉시 0으로 채움
                ClrUtil.clear(key);
                key = null;
            }
            destroyed = true;
        }
    }

    @Override
    public boolean isDestroyed() {
        return destroyed;
    }

    private void checkDestroyed() {
        if (destroyed) {
            throw new IllegalStateException("This key has already been destroyed.");
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;

        if (!(obj instanceof SecretKey that)) return false;

        String thatAlg = that.getAlgorithm();
        if (!(thatAlg.equalsIgnoreCase(this.algorithm))) {
            if ((!(thatAlg.equalsIgnoreCase("DESede")) || !(this.algorithm.equalsIgnoreCase("TripleDES")))
                    && (!(thatAlg.equalsIgnoreCase("TripleDES")) || !(this.algorithm.equalsIgnoreCase("DESede"))))
                return false;
        }

        byte[] thatKey = that.getEncoded();
        try {
            return MessageDigest.isEqual(this.key, thatKey);
        } finally {
            if (thatKey != null) {
                Arrays.fill(thatKey, (byte) 0);
            }
        }
    }

    @Override
    public int hashCode() {
        int retval = Arrays.hashCode(key);
        if (this.algorithm.equalsIgnoreCase("TripleDES")) return retval ^ "desede".hashCode();
        else return retval ^ this.algorithm.toLowerCase(Locale.ENGLISH).hashCode();
    }
}
