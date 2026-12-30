package com.nowone.cm.crypto.service.impl;

import com.nowone.cm.crypto.key.InitKeyService;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.PortableKeyCryptor;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.HexUtil;
import java.util.HexFormat;

public class DefaultPortableKeyCryptor implements PortableKeyCryptor {

    private static final int CIPHERTEXT_PREFIX_LENGTH = 11;
    private static final int KEY_PREFIX_LENGTH = 7;

    private final CryptoService cryptoService;

    private final InitKeyService initKeyService;

    public DefaultPortableKeyCryptor(CryptoService cryptoService, InitKeyService initKeyService) {
        this.cryptoService = cryptoService;
        this.initKeyService = initKeyService;
    }

    @Override
    public String encode(byte[] msgBytes) {
        CryptoResult kResult = null;
        byte[] kBytes = null;

        CryptoResult ivResult = null;
        byte[] ivBytes = null;
        byte[] base64UrlByte = null;

        try {

            kResult = cryptoService.getEncryptKey();
            kBytes = kResult.getResult();

            ivResult = cryptoService.getRandom(16);
            ivBytes = ivResult.getResult();

            String kStr = HexUtil.toHex(kBytes);
            String ivStr = HexUtil.toHex(ivBytes);

            return initKeyService.encrypt(msgBytes, kStr + "=" + ivStr) + ":" + ivStr;

        } finally {
            if (kResult != null) {
                kResult.clear();
            }

            if (ivResult != null) {
                ivResult.clear();
            }

            ClrUtil.clear(kBytes);
            ClrUtil.clear(ivBytes);
            ClrUtil.clear(base64UrlByte);
        }
    }

    /**
     * 기본 비밀 키 서비스의 휴대 입력 구조를 확인하고 기존 복호 서비스에 위임한다.
     */
    @Override
    public byte[] decode(String encMsg, String bdskisv) {
        // 다른 구현체나 하위 클래스는 같은 문자열 형식을 사용한다고 가정할 수 없다.
        if (initKeyService.getClass() != SecretInitKeyService.class) {
            return initKeyService.decrypt(bdskisv == null ? encMsg : encMsg + ":" + bdskisv);
        }

        if (!hasLegacyStructure(encMsg, bdskisv)) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        }

        try {
            return initKeyService.decrypt(bdskisv == null ? encMsg : encMsg + ":" + bdskisv);
        } catch (CmException | IllegalArgumentException | IndexOutOfBoundsException e) {
            // 제공자 메시지나 원인 예외를 가져오기 경계 밖으로 내보내지 않는다.
            throw new CmException(CmErrorCode.CRYPTO_ERROR);
        }
    }

    private static boolean hasLegacyStructure(String encMsg, String bdskisv) {
        if (encMsg == null) {
            return false;
        }

        int ivSeparator = encMsg.indexOf(':');
        if (ivSeparator >= 0) {
            if (bdskisv != null || ivSeparator == encMsg.length() - 1 || encMsg.indexOf(':', ivSeparator + 1) >= 0) {
                return false;
            }
        } else if (bdskisv != null && (bdskisv.isEmpty() || bdskisv.indexOf(':') >= 0)) {
            return false;
        }

        // IV 입력은 기존 서비스가 해시하는 문자열이므로 길이·문자 종류를 추가로 제한하지 않는다.
        String body = ivSeparator < 0 ? encMsg : encMsg.substring(0, ivSeparator);
        int partSeparator = body.indexOf('.');
        if (partSeparator < 0 || body.indexOf('.', partSeparator + 1) >= 0) {
            return false;
        }

        String first = body.substring(0, partSeparator).trim();
        String second = body.substring(partSeparator + 1).trim();
        if (first.length() < CIPHERTEXT_PREFIX_LENGTH || second.length() < KEY_PREFIX_LENGTH) {
            return false;
        }

        // 각 조각이 아니라 기존 규칙으로 재조립한 암호문과 키가 각각 완전한 바이트여야 한다.
        int ciphertextLength = CIPHERTEXT_PREFIX_LENGTH + (second.length() - KEY_PREFIX_LENGTH);
        int keyLength = KEY_PREFIX_LENGTH + (first.length() - CIPHERTEXT_PREFIX_LENGTH);
        return (ciphertextLength & 1) == 0 && (keyLength & 1) == 0 && hasHexDigits(first) && hasHexDigits(second);
    }

    private static boolean hasHexDigits(String part) {
        for (int i = 0; i < part.length(); i++) {
            if (!HexFormat.isHexDigit(part.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
