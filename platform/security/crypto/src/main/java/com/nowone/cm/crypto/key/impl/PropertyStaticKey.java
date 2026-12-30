/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.key.impl;

import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.util.ClrUtil;

/**
 * 설정 값을 저장 할 수 있는 키
 * @author nowone
 *
 */
public class PropertyStaticKey implements StaticKey {

    private final byte[] srcbt;
    private final byte[] srcbti;

    private final String alg;

    public PropertyStaticKey(String alg, byte[] dataBt) {
        this(alg, dataBt, null);
    }

    public PropertyStaticKey(String alg, byte[] dataBt, byte[] iv) {

        try {

            this.alg = alg;

            this.srcbt = dataBt.clone();

            if (iv != null && iv.length > 15) {
                this.srcbti = iv.clone();
            } else {
                this.srcbti = new byte[16];
                System.arraycopy(dataBt, 5, srcbti, 0, 16);
            }

            cbst(this.srcbt, 4, 10);
            cbst(this.srcbti, 3, 9);
        } finally {
            ClrUtil.clear(dataBt);
            ClrUtil.clear(iv);
        }
    }

    private byte[] cbst(byte[] b, int s, int e) {
        byte bb = b[s];
        b[s] = b[e];
        b[e] = bb;

        return b;
    }

    @Override
    public String getAlgo() {
        return alg;
    }

    @Override
    public byte[] getValue() {
        return cbst(srcbt.clone(), 4, 10);
    }

    @Override
    public byte[] getIValue() {
        return cbst(srcbti.clone(), 3, 9);
    }

    @Override
    public void clear() {
        ClrUtil.clear(srcbt);
        ClrUtil.clear(srcbti);
    }
}
