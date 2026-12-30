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

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.util.ClrUtil;

/**
 * 기본 히든 키 필요하면 새로운 키 만들어서 사용
 * 컴파일 산출물에서 키 추출 가능.
 * 테스트 용도와 다른 키와 결합을 위한 용도로 사용
 * @author nowone
 *
 */
public class DefaultStaticKey implements StaticKey {

    private final String algo;

    public DefaultStaticKey() {
        this(null);
    }

    public DefaultStaticKey(String algo) {
        if (algo == null) {
            this.algo = CryptoEnum.BLOCK_AES_GCM_NOPAD;
        } else {
            this.algo = algo;
        }
    }

    private final byte[] srcbt = new byte[] {
        -76, -44, -22, -19, 84, 0, -64, -91, 68, 5, -56, -112, 67, -19, -122, -42, 82, -5, -88, -103, -87, 71, 34, 48,
        68, -59, 85, -93, -92, -80, 117, -30
    };

    private final byte[] srcbti = new byte[] {0, -64, -91, -122, 5, 84, -112, 67, -19, 68, -42, 82, -5, -88, -103, -87};

    private byte[] cbst(byte[] b, int s, int e) {
        byte bb = b[s];
        b[s] = b[e];
        b[e] = bb;

        return b;
    }

    @Override
    public String getAlgo() {
        return algo;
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
