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
import com.nowone.cm.util.ClrUtil;
import java.security.PrivateKey;
import java.security.PublicKey;

public class PkiCryptoParam extends AbstractCryptoParam {

    /** 문자열 개인키 key */
    private byte[] bytePrivateKey;

    /** 문자열 공개키 key */
    private byte[] bytePublicKey;

    /** 개인키 key */
    private PrivateKey privateKey;

    /** 공개키 key */
    private PublicKey publicKey;

    public static class Builder {

        /** 암호화 알고리즘 */
        private String algo;

        /** encodedMsg 인코딩 */
        private EncodeType msgEncode = EncodeType.NONE;

        /** keyString 인코딩 */
        private EncodeType keyEncode = EncodeType.BASE64URL;

        /** 결과 값 인코딩 */
        private EncodeType encMsgEncode = EncodeType.BASE64URL;

        /** 원본 문자열 */
        private String msg;

        /** 암호화된 문자열 */
        private String encMsg;

        /** 문자열 개인키 key */
        private String strPrivateKey;

        /** 문자열 공개키 key */
        private String strPublicKey;

        /** 원본 byte */
        private byte[] msgBytes;

        /** 암호화된 byte */
        private byte[] encMsgBytes;

        /** 문자열 개인키 key */
        private byte[] bytePrivateKey;

        /** 문자열 공개키 key */
        private byte[] bytePublicKey;

        /** 개인키 key */
        private PrivateKey privateKey;

        /** 공개키 key */
        private PublicKey publicKey;

        public Builder() {}

        public Builder(PkiCryptoParam param) {

            this.algo = param.getAlgo();

            this.msgBytes = param.getMsgBytes();
            this.encMsgBytes = param.getEncMsgBytes();

            this.bytePrivateKey = param.bytePrivateKey;
            this.bytePublicKey = param.bytePublicKey;

            this.privateKey = param.privateKey;
            this.publicKey = param.publicKey;
        }

        public Builder algo(String algo) {
            this.algo = algo;
            return this;
        }

        public Builder msgEncode(EncodeType msgEncode) {
            this.msgEncode = msgEncode;
            return this;
        }

        public Builder encMsgEncode(EncodeType encMsgEncode) {
            this.encMsgEncode = encMsgEncode;
            return this;
        }

        public Builder keyEncode(EncodeType keyEncode) {
            this.keyEncode = keyEncode;
            return this;
        }

        public Builder encMsg(String encMsg) {
            this.encMsg = encMsg;
            return this;
        }

        public Builder msg(String msg) {
            this.msg = msg;
            return this;
        }

        public Builder strPrivateKey(String strPrivateKey) {
            this.strPrivateKey = strPrivateKey;
            return this;
        }

        public Builder strPublicKey(String strPublicKey) {
            this.strPublicKey = strPublicKey;
            return this;
        }

        public Builder encMsgBytes(byte[] encMsgBytes) {
            this.encMsgBytes = encMsgBytes;
            return this;
        }

        public Builder msgBytes(byte[] msgBytes) {
            this.msgBytes = msgBytes;
            return this;
        }

        public Builder bytePrivateKey(byte[] bytePrivateKey) {
            this.bytePrivateKey = bytePrivateKey;
            return this;
        }

        public Builder bytePublicKey(byte[] bytePublicKey) {
            this.bytePublicKey = bytePublicKey;
            return this;
        }

        public Builder privateKey(PrivateKey privateKey) {
            this.privateKey = privateKey;
            return this;
        }

        public Builder publicKey(PublicKey publicKey) {
            this.publicKey = publicKey;
            return this;
        }

        public PkiCryptoParam build() {
            if (msgBytes == null && msg != null) {
                this.msgBytes = CryptoParamUtil.toBytes(msg, msgEncode);
            }

            if (encMsgBytes == null && encMsg != null) {
                this.encMsgBytes = CryptoParamUtil.toBytes(encMsg, encMsgEncode);
            }

            if (bytePrivateKey == null && strPrivateKey != null) {
                this.bytePrivateKey = CryptoParamUtil.toBytes(strPrivateKey, keyEncode);
            }

            if (bytePublicKey == null && strPublicKey != null) {
                this.bytePublicKey = CryptoParamUtil.toBytes(strPublicKey, keyEncode);
            }
            return new PkiCryptoParam(this);
        }
    }

    private PkiCryptoParam(Builder builder) {
        super(builder.algo, builder.msgBytes, builder.encMsgBytes);

        this.bytePrivateKey = builder.bytePrivateKey;
        this.bytePublicKey = builder.bytePublicKey;

        this.privateKey = builder.privateKey;
        this.publicKey = builder.publicKey;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(PkiCryptoParam cryptParam) {
        return new Builder(cryptParam);
    }

    public byte[] getBytePrivateKey() {
        return copy(bytePrivateKey);
    }

    public byte[] getBytePublicKey() {
        return copy(bytePublicKey);
    }

    public PrivateKey getPrivateKey() {
        return privateKey;
    }

    public PublicKey getPublicKey() {
        return publicKey;
    }

    public void clear() {

        try {
            super.clear();
            ClrUtil.clear(bytePrivateKey);
            ClrUtil.clear(bytePublicKey);
            ClrUtil.clear(privateKey);
            ClrUtil.clear(publicKey);
        } catch (Exception e) {
            // 삭제 에러 무시
        }
    }
}
