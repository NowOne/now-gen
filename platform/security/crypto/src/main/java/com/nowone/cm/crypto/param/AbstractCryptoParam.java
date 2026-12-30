package com.nowone.cm.crypto.param;

import com.nowone.cm.util.ClrUtil;
import javax.security.auth.Destroyable;

public abstract class AbstractCryptoParam implements Destroyable {
    /** 암호화 알고리즘 */
    private final String algo;

    /** 원본 byte */
    private final byte[] msgBytes;

    /** 암호화된 byte */
    private final byte[] encMsgBytes;

    private boolean destroyed = false;

    public AbstractCryptoParam(String algo, byte[] msgBytes, byte[] encMsgBytes) {
        this.algo = algo;
        this.msgBytes = msgBytes;
        this.encMsgBytes = encMsgBytes;
    }

    public String getAlgo() {
        return algo;
    }

    public byte[] getEncMsgBytes() {
        return copy(encMsgBytes);
    }

    public byte[] getMsgBytes() {
        return copy(msgBytes);
    }

    public void clear() {
        ClrUtil.clear(encMsgBytes);
        ClrUtil.clear(msgBytes);
    }

    protected byte[] copy(byte[] bytes) {
        return CryptoParamUtil.copy(bytes);
    }

    @Override
    public void destroy() {
        clear();

        destroyed = true;
    }

    @Override
    public boolean isDestroyed() {
        return destroyed;
    }
}
