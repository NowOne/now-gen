package com.nowone.cm.crypto.param;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.util.ClrUtil;
import java.security.MessageDigest;
import javax.security.auth.Destroyable;

/**
 * 암복호화 결과
 */
public class CryptoResult implements Destroyable {

    private final byte[] msgBytes;

    private String eventType; // event type

    private boolean destroyed = false;

    public CryptoResult(byte[] msgBytes) {
        this(msgBytes, null);
    }

    public CryptoResult(byte[] msgBytes, String eventType) {
        this.msgBytes = msgBytes;
        this.eventType = eventType;
    }

    public byte[] getResult() {
        return getResult(true);
    }

    public String getEventType() {
        return eventType;
    }

    public byte[] getResult(boolean isCopy) {

        if (isCopy) {
            return CryptoParamUtil.copy(msgBytes);
        }

        return msgBytes;
    }

    public void clear() {
        ClrUtil.clear(msgBytes);
    }

    public String toStr(EncodeType encoding) {
        if (msgBytes == null) {
            return "";
        }

        return CryptoParamUtil.toStr(msgBytes, encoding);
    }

    public boolean isEqual(byte[] checkByte) {
        return MessageDigest.isEqual(msgBytes, checkByte);
    }

    @Override
    public void destroy() {
        clear();
        eventType = null;

        destroyed = true;
    }

    @Override
    public boolean isDestroyed() {
        return destroyed;
    }
}
