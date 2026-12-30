package com.nowone.cm.crypto.key.impl;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.util.ClrUtil;

/**
 * 입력한 키를 그대로 가지고있는 키
 */
public class InputStaticKey implements StaticKey {

    private final byte[] keyBytes;
    private final byte[] ivBytes;

    private final String algo;

    private int keyi1 = 4;
    private int keyi2 = 10;

    private int ivi1 = 3;
    private int ivi2 = 9;

    public InputStaticKey(byte[] keyBytes, byte[] ivBytes) {
        this(keyBytes, ivBytes, null);
    }

    public InputStaticKey(byte[] keyBytes, byte[] ivBytes, String algo) {
        this.keyBytes = cbst(keyBytes.clone(), keyi1, keyi2);
        this.ivBytes = cbst(ivBytes.clone(), ivi1, ivi2);

        if (algo != null) {
            this.algo = algo;
        } else {
            this.algo = CryptoEnum.BLOCK_AES_GCM_NOPAD;
            ;
        }

        ClrUtil.clear(keyBytes);
        ClrUtil.clear(ivBytes);
    }

    private byte[] cbst(byte[] b, int s, int e) {
        byte bb = b[s];
        b[s] = b[e];
        b[e] = bb;

        return b;
    }

    @Override
    public byte[] getValue() {
        return cbst(keyBytes.clone(), keyi1, keyi2);
    }

    @Override
    public byte[] getIValue() {
        return cbst(ivBytes.clone(), ivi1, ivi2);
    }

    @Override
    public String getAlgo() {
        return algo;
    }

    @Override
    public void clear() {
        ClrUtil.clear(keyBytes);
        ClrUtil.clear(ivBytes);
    }
}
