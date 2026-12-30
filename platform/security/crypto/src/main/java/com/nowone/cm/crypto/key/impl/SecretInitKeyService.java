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

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.InitKeyService;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.HexUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class SecretInitKeyService implements InitKeyService {

    private CryptoService cryptoService;

    private CryptoEnum.BlockType blockType = CryptoEnum.BlockType.ARIA_GCM_NOPAD;

    private CryptoEnum.HashType hashType = CryptoEnum.HashType.SHA256;

    private StaticKey staticKey = new DefaultStaticKey();

    private boolean isInit = false;

    private String iv;

    private String dm = "=";

    public SecretInitKeyService() {}

    public SecretInitKeyService(CryptoService cryptoService) {
        this(cryptoService, null);
    }

    public SecretInitKeyService(CryptoService cryptoService, String iv) {
        this(cryptoService, iv, null);
    }

    public SecretInitKeyService(CryptoService cryptoService, String iv, CryptoEnum.BlockType blockType) {
        this.init(cryptoService, blockType, iv);
    }

    public SecretInitKeyService(
            CryptoService cryptoService, String iv, CryptoEnum.BlockType blockType, CryptoEnum.HashType hashType) {
        if (hashType != null) {
            this.hashType = hashType;
        }
        this.init(cryptoService, blockType, iv);
    }

    @Override
    public void init(CryptoService cryptoService, CryptoEnum.BlockType blockType, String initValue) {

        if (isInit) {
            return;
        }

        if (cryptoService != null) {
            this.cryptoService = cryptoService;
        }

        if (initValue != null) {
            this.iv = initValue;
        }

        if (blockType != null) {
            this.blockType = blockType;
        }

        this.isInit = true;
    }

    private byte[] getSss(String sk, String iv, StaticKey defaultKey) {
        return HexUtil.fromHex(sk);
    }

    private byte[] getDdd(String sk, String iv, StaticKey defaultKey) {
        HashCryptoParam hashParam = null;
        CryptoResult cryptoResult = null;
        byte[] ob = null;
        try {
            String value = iv + HexUtil.toHex(defaultKey.getIValue());

            hashParam = new HashCryptoParam(value, hashType.name());
            cryptoResult = cryptoService.digestMsg(hashParam);

            ob = cryptoResult.getResult();
            int length = defaultKey.getIValue().length;
            if (isGCM()) {
                length = 12;
            }

            byte[] bb = new byte[length];
            System.arraycopy(ob, 0, bb, 0, length);

            return bb;
        } finally {
            ClrUtil.clear(ob);

            if (hashParam != null) {
                hashParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    private String getOrgString(String encStr) {
        String[] values = encStr.split("[.]");

        String org1 = values[0].trim();
        String org2 = values[1].trim();

        int idx = 11;
        String f1 = org1.substring(0, idx);
        String s2 = org1.substring(idx);

        int idx2 = 7;
        String s1 = org2.substring(0, idx2);
        String f2 = org2.substring(idx2);

        return f1 + f2 + "." + s1 + s2;
    }

    private String getSaveString(String encStr, String sk) {

        int idx = 11;
        String f1 = encStr.substring(0, idx);
        String f2 = encStr.substring(idx);

        int idx2 = 7;
        String s1 = sk.substring(0, idx2);
        String s2 = sk.substring(idx2);

        return f1 + s2 + "." + s1 + f2;
    }

    protected boolean isGCM() {
        return CryptoEnum.BlockType.AES_GCM_NOPAD == blockType || CryptoEnum.BlockType.ARIA_GCM_NOPAD == blockType;
    }

    @Override
    public String encrypt(byte[] msgBytes, String eckv) {
        byte[] sss = null;
        byte[] ddd = null;
        CryptoParam param = null;
        CryptoResult cryptoResult = null;
        try {
            String[] values = eckv.split("[" + dm + "]");

            String sk = values[0].trim();
            String iv = values[1].trim().toUpperCase();

            sss = getSss(sk, iv, staticKey);
            ddd = getDdd(sk, iv, staticKey);

            param = CryptoParam.builder()
                    .algo(blockType.name())
                    .msgBytes(msgBytes)
                    .keyBytes(sss)
                    .ivBytes(ddd)
                    .build();

            cryptoResult = cryptoService.encrypt(param);

            String encStr = cryptoResult.toStr(EncodeType.HEX);

            return getSaveString(encStr, sk);
        } finally {
            ClrUtil.clear(sss);
            ClrUtil.clear(ddd);
            ClrUtil.clear(msgBytes);

            if (param != null) {
                param.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    @Override
    public byte[] decrypt(File file) {

        try (InputStream is = new FileInputStream(file)) {

            Properties props = new Properties();
            props.load(is);

            String yeksthash = props.getProperty("custapp.yeksthash");

            return decrypt(yeksthash);

        } catch (IOException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    @Override
    public byte[] decrypt(String encOrgStr) {

        String[] arrOrgs = encOrgStr.split("[:]"); // a.b or a.b:iv

        String ivStr = iv;
        if (arrOrgs.length > 1) {
            encOrgStr = arrOrgs[0];
            ivStr = arrOrgs[1];
        }

        String orgStr = getOrgString(encOrgStr);

        String[] values = orgStr.split("[.]");

        String yekstatic = values[0].trim();

        String sk = values[1].trim();

        return decrypt(yekstatic, sk + dm + ivStr);
    }

    @Override
    public byte[] decrypt(String encStr, String eckv) {

        byte[] sss = null;
        byte[] ddd = null;
        CryptoParam param = null;
        CryptoResult cryptoResult = null;
        try {

            String yekstatic = encStr.trim();

            String[] values = eckv.split("[" + dm + "]");
            String sk = values[0].trim();
            String iv = values[1].trim().toUpperCase();

            sss = getSss(sk, iv, staticKey);
            ddd = getDdd(sk, iv, staticKey);

            param = CryptoParam.builder()
                    .algo(blockType.name())
                    .encMsg(yekstatic)
                    .encMsgEncode(EncodeType.HEX)
                    .keyBytes(sss)
                    .ivBytes(ddd)
                    .build();

            cryptoResult = cryptoService.decrypt(param);

            return cryptoResult.getResult();

        } finally {
            ClrUtil.clear(ddd);
            ClrUtil.clear(sss);
            if (param != null) {
                param.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    @Override
    public void clear() {
        if (staticKey != null) staticKey.clear();
    }
}
