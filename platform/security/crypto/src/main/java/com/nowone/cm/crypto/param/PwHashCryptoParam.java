/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.param;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.util.ClrUtil;
import javax.security.auth.Destroyable;

/**
 * 비밀번호 Hash 값
 * @author nowone
 *
 */
public class PwHashCryptoParam implements Destroyable {

    /** 암호화 알고리즘 */
    private final String algo;

    /** 반복회수 */
    private final int repeatCount;

    /** 원본 byte */
    private final char[] msgChars;

    private final byte[] saltBytes;

    private boolean destroyed = false;

    public static class Builder {

        /** 암호화 알고리즘 */
        private String algo = CryptoEnum.PW_PBKDF2_SHA256;

        private int repeatCount = 600000;

        /** 원본 byte */
        private char[] msgChars;

        private byte[] saltBytes;

        public Builder() {}

        public Builder(PwHashCryptoParam cryptParam) {
            this.algo = cryptParam.algo;
            this.msgChars = cryptParam.msgChars;
            this.saltBytes = cryptParam.saltBytes;
            this.repeatCount = cryptParam.repeatCount;
        }

        public Builder algo(String algo) {
            this.algo = algo;
            return this;
        }

        public Builder repeatCount(int repeatCount) {
            this.repeatCount = repeatCount;
            return this;
        }

        public Builder saltBytes(byte[] saltBytes) {
            this.saltBytes = saltBytes;
            return this;
        }

        public Builder msgChars(char[] msgChars) {
            this.msgChars = msgChars;
            return this;
        }

        public PwHashCryptoParam build() {
            return new PwHashCryptoParam(this);
        }
    }

    private PwHashCryptoParam(Builder builder) {
        this.algo = builder.algo;
        this.repeatCount = builder.repeatCount;
        this.msgChars = builder.msgChars;
        this.saltBytes = builder.saltBytes;
    }

    public PwHashCryptoParam(char[] msgChars, byte[] saltBytes) {
        this(msgChars, saltBytes, CryptoEnum.PW_PBKDF2_SHA256);
    }

    public PwHashCryptoParam(char[] msgChars, byte[] saltBytes, String algo) {
        this(msgChars, saltBytes, algo, 600000);
    }

    public PwHashCryptoParam(char[] msgChars, byte[] saltBytes, String algo, int repeatCount) {
        this.algo = algo;
        this.msgChars = msgChars;
        this.saltBytes = saltBytes;
        this.repeatCount = repeatCount;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(PwHashCryptoParam cryptParam) {

        return new Builder(cryptParam);
    }

    public String getAlgo() {
        return algo;
    }

    public int getRepeatCount() {
        return repeatCount;
    }

    public char[] getMsgChars() {
        return CryptoParamUtil.copy(msgChars);
    }

    public byte[] getSaltBytes() {
        return CryptoParamUtil.copy(saltBytes);
    }

    public void clear() {
        ClrUtil.clear(msgChars);
        ClrUtil.clear(saltBytes);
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
