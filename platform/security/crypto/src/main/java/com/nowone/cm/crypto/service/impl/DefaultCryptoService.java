/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.service.impl;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.constant.CryptoEnum.BlockType;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.abst.AbstractBaseCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import java.util.HexFormat;
import javax.crypto.AEADBadTagException;

public class DefaultCryptoService extends AbstractBaseCryptoService {

    // NIST SP 800-38A F.2.1의 AES-128 CBC 첫 블록과 공개 GCM 케이스 2.
    private static final String CBC_KEY = "2b7e151628aed2a6abf7158809cf4f3c";
    private static final String CBC_IV = "000102030405060708090a0b0c0d0e0f";
    private static final String CBC_PLAINTEXT = "6bc1bee22e409f96e93d7e117393172a";
    private static final String CBC_CIPHERTEXT = "7649abac8119b246cee98e9b12e9197d";
    private static final String CBC_PADDED_IV = "000102030405060708090a0b0c0d0e24";
    private static final String CBC_PADDED_PLAINTEXT = "6bc1bee22e409f96e93d7e11739317";
    private static final String GCM_KEY_AND_PLAINTEXT = "00000000000000000000000000000000";
    private static final String GCM_IV = "000000000000000000000000";
    private static final String GCM_CIPHERTEXT_AND_TAG =
            "0388dace60b6a392f328c2b971b2fe78ab6e47d42cec13bdf53a67b21257bddf";

    public DefaultCryptoService() {}

    @Override
    public void init() {}

    @Override
    protected String getProviderName() {
        return null;
    }

    /**
     * 현재 JDK 인스턴스의 AES-CBC 두 변형과 AES-GCM 기지값 및 GCM 인증 실패를 검사한다.
     * 서명·PBKDF2·인증서·FIPS 또는 제공자 전체 상태는 보증하지 않는다.
     * @return 지정한 AES 검사가 모두 일치하고 변조 태그가 정확한 인증 오류로 거부되면 true
     */
    @Override
    public boolean selfTest() {
        try {
            // 패딩 CBC는 마지막 입력이 01 XOR 24 = 2a XOR 0f라서 같은 공개 암호문을 사용한다.
            return verifyKnownAnswer(BlockType.AES_CBC_NOPAD, CBC_KEY, CBC_IV, CBC_PLAINTEXT, CBC_CIPHERTEXT)
                    && verifyKnownAnswer(
                            BlockType.AES_CBC_PKCS5, CBC_KEY, CBC_PADDED_IV, CBC_PADDED_PLAINTEXT, CBC_CIPHERTEXT)
                    && verifyKnownAnswer(
                            BlockType.AES_GCM_NOPAD,
                            GCM_KEY_AND_PLAINTEXT,
                            GCM_IV,
                            GCM_KEY_AND_PLAINTEXT,
                            GCM_CIPHERTEXT_AND_TAG)
                    && verifyOperation(
                            BlockType.AES_GCM_NOPAD,
                            GCM_KEY_AND_PLAINTEXT,
                            GCM_IV,
                            GCM_CIPHERTEXT_AND_TAG,
                            null,
                            SelfTestOperation.REJECT_TAG);
        } catch (RuntimeException exception) {
            // 검사 자료를 진단에 남기지 않는다. JVM Error는 전파한다.
            return false;
        }
    }

    @Override
    protected boolean isSeed() {

        return false;
    }

    @Override
    protected boolean isAria() {

        return false;
    }

    @Override
    protected boolean isAES() {
        return true;
    }

    @Override
    protected byte[] doCrypt(
            int cipherMode, byte[] encMsgBytes, byte[] keyBytes, byte[] ivBytes, CryptoEnum.BlockType blockType) {
        requireNotNull(blockType, "blockType");

        // 기본 JDK 구현의 지원 범위를 키·IV 초기화 및 JCA 호출 전에 확인한다.
        return switch (blockType) {
            case AES_CBC_NOPAD, AES_CBC_PKCS5, AES_GCM_NOPAD ->
                super.doCrypt(cipherMode, encMsgBytes, keyBytes, ivBytes, blockType);
            default -> throw unsupported("JDK BlockType", blockType);
        };
    }

    @Override
    protected boolean isSignRSA(CryptoEnum.SignType signType) {
        return true;
    }

    private boolean verifyKnownAnswer(BlockType blockType, String key, String iv, String plaintext, String ciphertext) {
        // 복호화 입력은 암호화 결과가 아닌 독립 고정 기댓값이다.
        return verifyOperation(blockType, key, iv, plaintext, ciphertext, SelfTestOperation.ENCRYPT)
                && verifyOperation(blockType, key, iv, ciphertext, plaintext, SelfTestOperation.DECRYPT);
    }

    private boolean verifyOperation(
            BlockType blockType, String key, String iv, String input, String expected, SelfTestOperation operation) {
        byte[] keyBytes = null;
        byte[] ivBytes = null;
        byte[] inputBytes = null;
        byte[] expectedBytes = null;
        CryptoParam cryptoParam = null;
        CryptoResult cryptoResult = null;
        try {
            // 호출마다 소유 배열을 새로 만들고, 빌더가 실패해도 이미 만든 배열을 정리한다.
            HexFormat hex = HexFormat.of();
            keyBytes = hex.parseHex(key);
            ivBytes = hex.parseHex(iv);
            inputBytes = hex.parseHex(input);
            if (expected != null) {
                expectedBytes = hex.parseHex(expected);
            }
            if (operation == SelfTestOperation.REJECT_TAG) {
                // 이 입력 사본의 마지막 태그 비트만 바꾼다.
                inputBytes[inputBytes.length - 1] ^= 1;
            }
            boolean encrypting = operation == SelfTestOperation.ENCRYPT;
            CryptoParam.Builder builder = CryptoParam.builder()
                    .algo(blockType.name())
                    .keyLength(16)
                    .keyBytes(keyBytes)
                    .ivBytes(ivBytes)
                    .useIvFromKey(false);
            cryptoParam = encrypting
                    ? builder.msgBytes(inputBytes).build()
                    : builder.encMsgBytes(inputBytes).build();

            try {
                cryptoResult = encrypting ? encrypt(cryptoParam) : decrypt(cryptoParam);
            } catch (CmException exception) {
                return operation == SelfTestOperation.REJECT_TAG
                        && CmErrorCode.CRYPTO_ERROR.isEqual(exception.getErrorId())
                        && exception.getCause() instanceof AEADBadTagException;
            }
            // 변조된 입력에 대한 어떤 반환도 인증 거부로 인정하지 않는다.
            return operation != SelfTestOperation.REJECT_TAG
                    && cryptoResult != null
                    && cryptoResult.isEqual(expectedBytes);
        } finally {
            if (cryptoResult != null) {
                cryptoResult.clear();
            }
            if (cryptoParam != null) {
                cryptoParam.clear();
            }
            ClrUtil.clear(keyBytes);
            ClrUtil.clear(ivBytes);
            ClrUtil.clear(inputBytes);
            ClrUtil.clear(expectedBytes);
        }
    }

    private enum SelfTestOperation {
        ENCRYPT,
        DECRYPT,
        REJECT_TAG
    }
}
