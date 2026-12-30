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

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.util.ClrUtil;
import java.io.InputStream;
import javax.security.auth.Destroyable;

/**
 * Message Digest, Hash 값
 * @author nowone
 *
 */
public class HashCryptoParam implements Destroyable {

    /** 암호화 알고리즘 */
    private String algo;

    /** 반복회수 */
    private int repeatCount = 1;

    /** 원본 byte */
    private byte[] msgBytes;

    /** hash 생성 stream */
    private InputStream inputStream;

    private boolean destroyed = false;

    public static class Builder {

        /** 암호화 알고리즘 */
        private String algo = CryptoEnum.MD_SHA256;

        private int repeatCount = 1;

        /** encodedMsg 인코딩 */
        private EncodeType msgEncode = EncodeType.NONE;

        /** 원본 문자열 */
        private String msg;

        /** 원본 byte */
        private byte[] msgBytes;

        private InputStream inputStream;

        public Builder() {}

        public Builder(HashCryptoParam cryptParam) {
            this.algo = cryptParam.algo;

            this.msgBytes = cryptParam.msgBytes;

            this.inputStream = cryptParam.inputStream;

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

        public Builder msg(String msg) {
            this.msg = msg;
            return this;
        }

        public Builder msgEncode(EncodeType msgEncode) {
            this.msgEncode = msgEncode;
            return this;
        }

        public Builder msgBytes(byte[] msgBytes) {
            this.msgBytes = msgBytes;
            return this;
        }

        public Builder inputStream(InputStream inputStream) {
            this.inputStream = inputStream;
            return this;
        }

        public HashCryptoParam build() {
            if (this.msgBytes == null && msg != null) {
                this.msgBytes = CryptoParamUtil.toBytes(msg, msgEncode);
            }

            return new HashCryptoParam(this);
        }
    }

    private HashCryptoParam(Builder builder) {
        this.algo = builder.algo;
        this.repeatCount = builder.repeatCount;
        this.msgBytes = builder.msgBytes;
        this.inputStream = builder.inputStream;
    }

    public HashCryptoParam(byte[] msgBytes) {
        this(msgBytes, CryptoEnum.MAC_SHA256);
    }

    public HashCryptoParam(byte[] msgBytes, String algo) {
        this.algo = algo;
        this.msgBytes = msgBytes;
    }

    public HashCryptoParam(byte[] msgBytes, String algo, int repeatCount) {
        this.algo = algo;
        this.msgBytes = msgBytes;
        this.repeatCount = repeatCount;
    }

    public HashCryptoParam(String msg) {
        this(msg, CryptoEnum.MAC_SHA256);
    }

    public HashCryptoParam(String msg, String algo) {
        this(CryptoParamUtil.toBytes(msg, EncodeType.NONE), algo);
    }

    public HashCryptoParam(String msg, String algo, int repeatCount) {
        this(CryptoParamUtil.toBytes(msg, EncodeType.NONE), algo, repeatCount);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(HashCryptoParam cryptParam) {

        return new Builder(cryptParam);
    }

    public String getAlgo() {
        return algo;
    }

    public int getRepeatCount() {
        return repeatCount;
    }

    public byte[] getMsgBytes() {
        return copy(msgBytes);
    }

    public InputStream getInputStream() {
        return inputStream;
    }

    public void clear() {
        ClrUtil.clear(msgBytes);
    }

    private byte[] copy(byte[] bytes) {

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
