/*
 * Copyright 2024 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-05-08 17:08:11
 */
package com.nowone.cm.crypto.param;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.util.ClrUtil;

/**
 * 대칭키 문자열 파라미터 (AES, ARIA, ...)
 * @author nowone
 *
 */
public class CryptoParam extends AbstractCryptoParam {

    /** key byte */
    private final byte[] keyBytes;

    /** iv byte */
    private final byte[] ivBytes;

    /** iv가 없으면 key byte를 사용 여부 */
    private final boolean useIvFromKey;

    /** 옵션과 별개로 현재 IV가 실제로 키에서 만들어졌는지 기록한다. */
    private final boolean keyDerivedIv;

    /** 키 길이 */
    private final int keyLength;

    /** iv 길이 */
    private final int ivLength;

    public static class Builder {

        /** encodedMsg 인코딩 */
        private EncodeType msgEncode = EncodeType.NONE;

        /** keyString 인코딩 */
        private EncodeType keyEncode = EncodeType.BASE64URL;

        /** 결과 값 인코딩 */
        private EncodeType encMsgEncode = EncodeType.NONE;

        /** 암호화 알고리즘 */
        private String algo;

        /** 원본 문자열 */
        private String msg;

        /** 암호화된 문자열 */
        private String encMsg;

        /** 문자열 key */
        private String key;

        /** 문자열 iv */
        private String iv;

        /** 원본 byte */
        private byte[] msgBytes;

        /** 암호화된 byte */
        private byte[] encMsgBytes;

        /** key byte */
        private byte[] keyBytes;

        /** iv byte */
        private byte[] ivBytes;

        /** iv가 없으면 key byte를 사용 여부 */
        private boolean useIvFromKey = true;

        private boolean keyDerivedIv;

        private int keyLength = 32;

        private int ivLength = 16;

        public Builder() {}

        public Builder(CryptoParam cryptoParam) {

            this.algo = cryptoParam.getAlgo();

            this.msgBytes = cryptoParam.getMsgBytes();
            this.encMsgBytes = cryptoParam.getEncMsgBytes();

            this.keyBytes = cryptoParam.getKeyBytes();
            this.ivBytes = cryptoParam.getIvBytes();
            this.useIvFromKey = cryptoParam.useIvFromKey;
            this.keyDerivedIv = cryptoParam.keyDerivedIv;
            this.keyLength = cryptoParam.keyLength;
            this.ivLength = cryptoParam.ivLength;
        }

        public CryptoParam build() {

            if (msgBytes == null && msg != null) {
                this.msgBytes = CryptoParamUtil.toBytes(msg, msgEncode);
            }

            if (encMsgBytes == null && encMsg != null) {
                this.encMsgBytes = CryptoParamUtil.toBytes(encMsg, encMsgEncode);
            }

            if (keyBytes == null && key != null) {
                this.keyBytes = CryptoParamUtil.toBytes(key, keyEncode);
            }

            if (ivBytes == null && iv != null) {
                this.ivBytes = CryptoParamUtil.toBytes(iv, keyEncode);
                this.keyDerivedIv = false;
            }

            if (this.keyBytes != null && this.keyBytes.length != this.keyLength) {
                this.keyBytes = CryptoParamUtil.getKeyByte(keyBytes, keyLength);
            }

            if (this.keyBytes != null && this.ivBytes == null && useIvFromKey && !isGcm()) {
                // 기존 경로에만 키 유래 IV를 허용하고 복사·재사용에 필요한 출처를 남긴다.
                this.ivBytes = CryptoParamUtil.getIvByte(this.ivBytes, this.keyBytes, ivLength);
                this.keyDerivedIv = true;
            }
            /*
            else if (this.ivBytes != null && this.ivBytes.length != this.ivLength) {
                this.ivBytes = CryptoParamUtil.getIvByte(this.ivBytes, this.ivLength);
            }
            */

            return new CryptoParam(this);
        }

        public Builder msgEncode(EncodeType msgEncode) {
            this.msgEncode = msgEncode;
            return this;
        }

        public Builder keyEncode(EncodeType keyEncode) {
            this.keyEncode = keyEncode;
            return this;
        }

        public Builder encMsgEncode(EncodeType encMsgEncode) {
            this.encMsgEncode = encMsgEncode;
            return this;
        }

        public Builder algo(String algo) {
            this.algo = algo;

            if (isGcm()) {
                ivLength = 12;
                if (keyDerivedIv) {
                    // 원래 파라미터의 배열을 지우지 않고 빌더의 참조만 버린다.
                    ivBytes = null;
                    keyDerivedIv = false;
                }
            }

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

        public Builder key(String key) {
            this.key = key;

            return this;
        }

        public Builder iv(String iv) {
            if (isGcm()) {
                ivBytes = null;
                keyDerivedIv = false;
            }
            this.iv = iv;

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

        public Builder keyBytes(byte[] keyBytes) {
            this.keyBytes = keyBytes;

            return this;
        }

        public Builder ivBytes(byte[] ivBytes) {
            if (isGcm()) {
                iv = null;
            }
            this.ivBytes = ivBytes;
            this.keyDerivedIv = false;
            return this;
        }

        public Builder useIvFromKey(boolean useIvFromKey) {
            this.useIvFromKey = useIvFromKey;
            return this;
        }

        public Builder keyLength(int keyLength) {
            this.keyLength = keyLength;
            return this;
        }

        public Builder ivLength(int ivLength) {
            this.ivLength = ivLength;
            return this;
        }

        private boolean isGcm() {
            return CryptoEnum.BLOCK_AES_GCM_NOPAD.equals(algo) || CryptoEnum.BLOCK_ARIA_GCM_NOPAD.equals(algo);
        }
    }

    private CryptoParam(Builder builder) {
        super(builder.algo, builder.msgBytes, builder.encMsgBytes);

        this.useIvFromKey = builder.useIvFromKey;
        this.keyDerivedIv = builder.keyDerivedIv;

        this.keyBytes = builder.keyBytes;
        if (keyBytes != null) {
            this.keyLength = keyBytes.length;
        } else {
            this.keyLength = builder.keyLength;
        }

        this.ivBytes = builder.ivBytes;
        if (ivBytes != null) {
            this.ivLength = ivBytes.length;
        } else {
            this.ivLength = builder.ivLength;
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(CryptoParam cryptParam) {
        return new Builder(cryptParam);
    }

    public byte[] getKeyBytes() {
        return copy(keyBytes);
    }

    public byte[] getIvBytes() {
        return copy(ivBytes);
    }

    public boolean getUseIvFromKey() {
        return useIvFromKey;
    }

    public int getKeyLength() {
        return keyLength;
    }

    public int getIvLength() {
        return ivLength;
    }

    public void clear() {
        super.clear();
        ClrUtil.clear(keyBytes);
        ClrUtil.clear(ivBytes);
    }
}
