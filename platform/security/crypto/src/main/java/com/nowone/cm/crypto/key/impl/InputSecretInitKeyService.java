package com.nowone.cm.crypto.key.impl;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.constant.CryptoEnum.BlockType;
import com.nowone.cm.crypto.key.InitKeyService;
import com.nowone.cm.crypto.key.InputKeyHolder;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.HexUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * 비밀번호를 입력받아 키를 생성
 * salt와 키는 인스턴스에 보관하고 IV는 암호화 레코드마다 새로 생성한다.
 * @author nowone
 *
 */
public class InputSecretInitKeyService implements InitKeyService {

    protected CryptoService cryptoService;

    private final InputKeyHolder inputKeyHolder = InputKeyHolder.getInstance();

    private final String pbkdf2Algo = "PBKDF2WithHmacSHA256";

    private final String algo;

    private static final int PBKDF2_KEY_BITS = 256;
    private static final int PBKDF2_ITERATIONS = 600_000; // 정책 정정
    private static final int SALT_LEN = 16;
    private static final int IV_LEN = 12;

    private byte[] saltBytes = null;

    private byte[] keyBytes = null;

    public InputSecretInitKeyService(CryptoService cryptoService) {
        this(cryptoService, null);
    }

    public InputSecretInitKeyService(CryptoService cryptoService, String algo) {

        if (algo == null) {
            this.algo = CryptoEnum.BLOCK_AES_GCM_NOPAD;
        } else {
            this.algo = algo;
        }

        this.cryptoService = cryptoService;
    }

    @Override
    public void init(CryptoService cryptoService, BlockType defaultBlockType, String initValue) {
        // do nothing

    }

    protected String toStr(byte[] bytes) {
        return HexUtil.toHex(bytes);
    }

    protected byte[] toBytes(String value) {
        return HexUtil.fromHex(value);
    }

    protected byte[] getSaltBytes() {
        if (saltBytes == null) {
            saltBytes = cryptoService.getRandomByte(SALT_LEN);
        }

        return saltBytes;
    }

    protected byte[] getKeyBytes() {

        if (keyBytes == null) {
            CryptoResult cryptoResult = null;
            char[] password = null;
            try {
                password = inputKeyHolder.getPassword();

                cryptoResult = cryptoService.hashPBKDF2(
                        pbkdf2Algo, password, getSaltBytes(), PBKDF2_KEY_BITS, PBKDF2_ITERATIONS);
                keyBytes = cryptoResult.getResult();
            } finally {
                ClrUtil.clear(password);

                if (cryptoResult != null) cryptoResult.clear();
            }
        }

        return keyBytes.clone();
    }

    protected byte[] getIvBytes() {
        return cryptoService.getRandomByte(IV_LEN);
    }

    /**
     * enc.iv.salt 형태로 저장 hex
     * @param encBytes
     * @return
     */
    protected String getSaveString(byte[] encBytes, byte[] ivBytes) {
        return toStr(encBytes) + "." + toStr(ivBytes) + "." + toStr(getSaltBytes());
    }

    // ============================================================

    @Override
    public String encrypt(byte[] msgBytes, String eckv) {

        CryptoParam cryptParam = null;
        CryptoResult cryptoResult = null;
        byte[] ivBytes = null;
        try {
            ivBytes = getIvBytes();
            cryptParam = CryptoParam.builder()
                    .algo(algo)
                    .msgBytes(msgBytes)
                    .keyBytes(getKeyBytes())
                    .ivBytes(ivBytes)
                    .build();

            cryptoResult = cryptoService.encrypt(cryptParam);

            // 파라미터가 같은 IV 배열을 보유하므로 정리 전에 저장 문자열을 만든다.
            return getSaveString(cryptoResult.getResult(), ivBytes);
        } finally {
            ClrUtil.clear(msgBytes);
            // 파라미터를 만들기 전에 실패해도 이미 생성한 IV는 정리한다.
            ClrUtil.clear(ivBytes);

            if (cryptParam != null) cryptParam.clear();
            if (cryptoResult != null) cryptoResult.clear();
        }
    }

    @Override
    public byte[] decrypt(String encOrgStr) {
        return decrypt(encOrgStr, null);
    }

    @Override
    public byte[] decrypt(String encStr, String eckv) {

        CryptoParam cryptParam = null;
        CryptoResult cryptoResult = null;
        try {

            String[] values = encStr.split("[.]");
            String encKeyStr = values[0].trim();
            String ivStr = values[1].trim();
            String saltStr = values[2].trim();

            byte[] ivBytes = toBytes(ivStr);
            this.saltBytes = toBytes(saltStr);

            cryptParam = CryptoParam.builder()
                    .algo(algo)
                    .encMsgBytes(toBytes(encKeyStr))
                    .keyBytes(getKeyBytes())
                    .ivBytes(ivBytes)
                    .build();

            cryptoResult = cryptoService.decrypt(cryptParam);

            return cryptoResult.getResult();

        } finally {
            if (cryptParam != null) cryptParam.clear();
            if (cryptoResult != null) cryptoResult.clear();
        }
    }

    @Override
    public byte[] decrypt(File file) {
        try (InputStream is = new FileInputStream(file)) {

            Properties props = new Properties();
            props.load(is);

            String yeksthash = props.getProperty("custapp.yeksthash");

            return decrypt(yeksthash, null);

        } catch (IOException e) {
            throw new CmException(e);
        }
    }

    @Override
    public void clear() {
        ClrUtil.clear(keyBytes);
        ClrUtil.clear(saltBytes);

        if (inputKeyHolder != null) {
            inputKeyHolder.clear();
        }
    }
}
