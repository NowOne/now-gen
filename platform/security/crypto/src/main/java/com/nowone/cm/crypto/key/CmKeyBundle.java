package com.nowone.cm.crypto.key;

import com.nowone.cm.util.ClrUtil;
import java.util.Objects;
import javax.security.auth.Destroyable;

/**
 * Key와 IV 바이트를 안전하게 저장하고 관리하는 번들 클래스
 * // AES-256: 32 bytes, GCM IV: 12 bytes
 */
public class CmKeyBundle implements Destroyable {
    private byte[] keyBytes;
    private byte[] ivBytes;
    private String algo;
    private boolean destroyed = false;

    public CmKeyBundle(byte[] keyBytes, byte[] ivBytes) {
        this(keyBytes, ivBytes, null);
    }

    public CmKeyBundle(byte[] keyBytes, String algo) {
        this(keyBytes, null, algo);
    }

    public CmKeyBundle(byte[] keyBytes, byte[] ivBytes, String algo) {

        this.algo = algo;

        // 방어적 복사를 통해 외부에서의 수정을 차단
        this.keyBytes = Objects.requireNonNull(keyBytes).clone();

        if (ivBytes != null) {
            this.ivBytes = ivBytes.clone();
        }
    }

    public byte[] getKeyBytes() {
        checkDestroyed();
        return keyBytes.clone(); // 원본 보호를 위해 복사본 반환
    }

    public byte[] getIvBytes() {
        checkDestroyed();
        return (ivBytes == null) ? new byte[0] : ivBytes.clone();
    }

    public String getAlgo() {
        return algo;
    }

    /**
     * Key의 바이트 길이를 반환합니다.
     */
    public int getKeyLength() {
        checkDestroyed();
        return this.keyBytes.length;
    }

    /**
     * IV의 바이트 길이를 반환합니다.
     */
    public int getIvLength() {
        checkDestroyed();
        return this.ivBytes.length;
    }

    /**
     * 메모리 내의 키와 IV 바이트를 0으로 채워 소각
     */
    @Override
    public void destroy() {
        ClrUtil.clear(keyBytes);
        ClrUtil.clear(ivBytes);

        destroyed = true;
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
}
