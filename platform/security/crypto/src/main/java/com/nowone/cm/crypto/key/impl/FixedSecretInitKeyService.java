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
import com.nowone.cm.util.StringByteUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Properties;

/**
 * 고정된 값을 이용해서 키를 생성
 * 예) hardware 정보 등
 * @author nowone
 *
 */
public class FixedSecretInitKeyService implements InitKeyService {

    protected CryptoService cryptoService;

    protected CryptoEnum.BlockType blockType = CryptoEnum.BlockType.ARIA_CBC_PKCS5;

    protected CryptoEnum.MacType macType = CryptoEnum.MacType.SHA256;

    protected CryptoEnum.HashType hashType = CryptoEnum.HashType.SHA256;

    private boolean isInit = false;

    protected Map<String, String> infoMap;

    private String dm = "=";

    private volatile byte[] cachedKey;
    private volatile byte[] cachedIv;

    public FixedSecretInitKeyService() {}

    public FixedSecretInitKeyService(CryptoService cryptoService, Map<String, String> infoMap) {
        this(cryptoService, infoMap, null);
    }

    public FixedSecretInitKeyService(
            CryptoService cryptoService, Map<String, String> infoMap, CryptoEnum.BlockType blockType) {
        this(cryptoService, infoMap, blockType, null);
    }

    public FixedSecretInitKeyService(
            CryptoService cryptoService,
            Map<String, String> infoMap,
            CryptoEnum.BlockType blockType,
            CryptoEnum.MacType macType) {
        this(cryptoService, infoMap, blockType, macType, null);
    }

    public FixedSecretInitKeyService(
            CryptoService cryptoService,
            Map<String, String> infoMap,
            CryptoEnum.BlockType blockType,
            CryptoEnum.MacType macType,
            CryptoEnum.HashType hashType) {
        this.infoMap = infoMap;
        if (macType != null) {
            this.macType = macType;
        }

        if (hashType != null) {
            this.hashType = hashType;
        }

        this.init(cryptoService, blockType, null);
    }

    @Override
    public void init(CryptoService cryptoService, CryptoEnum.BlockType blockType, String initValue) {

        if (isInit) {
            return;
        }

        this.cryptoService = cryptoService;

        if (blockType != null) {
            this.blockType = blockType;
        }

        this.isInit = true;
    }

    protected String getDm() {
        return this.dm;
    }

    protected byte[] digestMsg(String value, int count) {
        if (count < 1) {
            count = 1;
        }

        if (count > 10) {
            count = 10;
        }

        String algo = hashType.name();
        byte[] resultByte = StringByteUtil.toBytes(value);

        byte[] prev = null;
        try {
            for (int i = 0; i < count; i++) {
                HashCryptoParam param = new HashCryptoParam(resultByte, algo);
                CryptoResult r = cryptoService.digestMsg(param);
                byte[] next = r.getResult();
                try {
                    if (prev != null) {
                        ClrUtil.clear(prev);
                    }

                    prev = resultByte;
                    resultByte = next;
                } finally {
                    param.clear();
                    r.clear();
                }
            }
            return resultByte;
        } finally {
            if (prev != null) ClrUtil.clear(prev);
        }
    }

    protected String getKeyValue() {
        return infoMap.get("PID") + infoMap.get("PIDF");
    }

    protected byte[] getKeyBytes() {

        byte[] result = cachedKey;
        if (result == null) {
            synchronized (this) {
                result = cachedKey;
                if (result == null) {
                    result = getKeyBytes(getKeyValue());
                    cachedKey = result;
                }
            }
        }
        return result.clone();
    }

    protected byte[] getKeyBytes(String value) {
        CryptoResult cryptoResult = null;
        try {
            cryptoResult = cryptoService.getFixedEncryptKey(256, digestMsg(value, 7));

            return cryptoResult.getResult();

        } finally {
            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    public String getKey() {
        return getKey(getKeyValue());
    }

    public String getKey(String value) {
        byte[] keyBytes = null;
        try {
            keyBytes = getKeyBytes(value);

            return HexUtil.toHex(keyBytes);

        } finally {
            ClrUtil.clear(keyBytes);
        }
    }

    protected String getIvValue() {
        return infoMap.get("PID");
    }

    protected byte[] getIvBytes() {

        byte[] result = cachedIv;
        if (result == null) {
            synchronized (this) {
                result = cachedIv;
                if (result == null) {
                    result = getIvBytes(getIvValue());
                    cachedIv = result;
                }
            }
        }
        return result.clone();
    }

    protected byte[] getIvBytes(String value) {
        byte[] resultBytes = digestMsg(value, 3);

        byte[] ivBytes = new byte[16];
        System.arraycopy(resultBytes, 0, ivBytes, 0, 16);

        return ivBytes;
    }

    /*
    public String getIv() {
    	return getIv(getIvValue());
    }

    public String getIv(String value) {
    	byte[] ivBytes = getIvBytes(value);

       	return HexUtil.byteToHex(ivBytes);
    }
    */

    protected String getMacKeyValue() {
        return infoMap.get("PIDF") + infoMap.get("PID");
    }

    protected byte[] getMacKeyBytes() {
        return getMacKeyBytes(getMacKeyValue());
    }

    protected byte[] getMacKeyBytes(String value) {

        CryptoResult cryptoResult = null;
        try {
            cryptoResult = cryptoService.getFixedEncryptKey(256, digestMsg(value, 11));

            return cryptoResult.getResult();
        } finally {
            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    /*
    public String getMacKey() {
    	return getMacKey(getMacKeyValue());
    }

    public String getMacKey(String value) {

    	byte[] resultBytes = null;
    	try {
    		resultBytes = getMacKeyBytes(value);

    		return HexUtil.byteToHex(resultBytes);
    	} finally {
    		ClrUtil.clear(resultBytes);
    	}
    }
    */

    public String getMac(String source) {

        return getMac(source, getMacKeyBytes());
    }

    public String getMac(String source, byte[] keyBytes) {

        CryptoParam param = null;
        CryptoResult cryptoResult = null;
        try {
            param = CryptoParam.builder()
                    .algo(macType.name())
                    .msgBytes(HexUtil.fromHex(source))
                    .keyBytes(keyBytes)
                    .build();

            cryptoResult = cryptoService.getMACHash(param);

            return cryptoResult.toStr(EncodeType.HEX);

        } finally {

            ClrUtil.clear(keyBytes);

            if (param != null) {
                param.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    public boolean verifyMac(String source, String encMac) {

        CryptoParam param = null;
        try {
            param = CryptoParam.builder()
                    .algo(macType.name())
                    .msgBytes(HexUtil.fromHex(source))
                    .encMsgBytes(HexUtil.fromHex(encMac))
                    .keyBytes(getMacKeyBytes())
                    .build();

            return cryptoService.verifyMac(param);

        } finally {
            if (param != null) {
                param.clear();
            }
        }
    }

    protected String getSaveString(String encStr, String hmac) {
        return encStr + "." + hmac;
    }

    @Override
    public String encrypt(byte[] msgBytes, String eckv) {

        StaticKey defaultKey = new DefaultStaticKey();
        byte[] sss = null;
        byte[] ddd = null;
        CryptoParam param = null;
        CryptoResult cryptoResult = null;
        try {

            // eckv 사용하지 않음
            sss = getKeyBytes();
            ddd = getIvBytes();

            param = CryptoParam.builder()
                    .algo(blockType.name())
                    .msgBytes(msgBytes)
                    .keyBytes(sss)
                    .ivBytes(ddd)
                    .build();

            cryptoResult = cryptoService.encrypt(param);

            String encStr = cryptoResult.toStr(EncodeType.HEX);
            String hmacStr = getMac(encStr);

            return getSaveString(encStr, hmacStr);
        } finally {
            ClrUtil.clear(sss);
            ClrUtil.clear(ddd);
            ClrUtil.clear(msgBytes);
            defaultKey.clear();

            if (param != null) {
                param.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    @Override
    public byte[] decrypt(String encOrgStr) {

        return decrypt(encOrgStr, null);
    }

    @Override
    public byte[] decrypt(String encStr, String eckv) {

        StaticKey defaultKey = new DefaultStaticKey();
        byte[] sss = null;
        byte[] ddd = null;
        CryptoParam param = null;
        CryptoResult cryptoResult = null;
        try {

            String[] values = encStr.split("[.]");
            String yekstatic = values[0].trim();
            String hmacValue = values[1].trim();

            // hmacValue 검사
            boolean isMac = verifyMac(yekstatic, hmacValue);

            if (!isMac) {
                throw new CmException(CmErrorCode.VERIFY_MAC_INVALID);
            }

            // eckv 사용하지 않음
            sss = getKeyBytes();
            ddd = getIvBytes();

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
            defaultKey.clear();
            ClrUtil.clear(sss);
            ClrUtil.clear(ddd);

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
    public void clear() {
        // TODO Auto-generated method stub

    }
}
