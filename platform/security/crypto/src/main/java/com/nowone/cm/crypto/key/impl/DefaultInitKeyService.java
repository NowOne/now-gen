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
import com.nowone.cm.crypto.key.InitKeyService;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.HexUtil;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class DefaultInitKeyService implements InitKeyService {

    protected boolean isInit = false;

    public DefaultInitKeyService() {}

    @Override
    public void init(CryptoService cryptoService, CryptoEnum.BlockType defaultBlockType, String initValue) {

        if (isInit) {
            return;
        }

        this.isInit = true;
    }

    @Override
    public String encrypt(byte[] msgBytes, String eckv) {
        return HexUtil.toHex(msgBytes);
    }

    @Override
    public byte[] decrypt(File file) {

        InputStream is = null;
        try {

            is = new FileInputStream(file);

            Properties props = new Properties();
            props.load(is);

            String yeksthash = props.getProperty("custapp.yeksthash");

            return decrypt(yeksthash);

        } catch (IOException e) {
            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        } finally {
            if (is != null) {
                try {
                    is.close();
                } catch (Exception e) {
                }
            }
        }
    }

    @Override
    public byte[] decrypt(String encStr) {
        return decrypt(encStr, null);
    }

    @Override
    public byte[] decrypt(String encStr, String eckv) {
        return HexUtil.fromHex(encStr);
    }

    @Override
    public void clear() {
        // do nothing

    }
}
