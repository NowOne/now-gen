/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.license.impl;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.license.LicenseSign;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.util.Base64Util;
import java.security.KeyPair;

public class DefaultLicenseSign implements LicenseSign {

    private CryptoService cryptoService;
    private KeyPair keyPair;

    private CryptoEnum.SignType signType = CryptoEnum.SignType.PS256;

    public DefaultLicenseSign(CryptoService cryptoService, KeyPair keyPair) {
        this(cryptoService, keyPair, null);
    }

    public DefaultLicenseSign(CryptoService cryptoService, KeyPair keyPair, CryptoEnum.SignType signType) {
        this.cryptoService = cryptoService;
        this.keyPair = keyPair;
        if (signType != null) {
            this.signType = signType;
        }
    }

    @Override
    public String sign(String source) {
        PkiCryptoParam signParam = null;
        CryptoResult cryptoResult = null;

        try {
            signParam = PkiCryptoParam.builder()
                    .algo(signType.name())
                    .msg(source)
                    .msgEncode(EncodeType.NONE)
                    .privateKey(keyPair.getPrivate())
                    .build();
            cryptoResult = cryptoService.sign(signParam);
            String signedSource = cryptoResult.toStr(EncodeType.BASE64URL);

            return Base64Util.toBase64Url(source) + "." + signedSource + "."
                    + Base64Util.toBase64Url(keyPair.getPublic().getEncoded());
        } finally {
            if (signParam != null) {
                signParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }

    @Override
    public boolean verify(String licenseSource, String publicKey) {
        PkiCryptoParam signParam = null;
        CryptoResult cryptoResult = null;

        try {
            String[] values = licenseSource.split("[.]"); /* . 정규 예약어 \\. */

            if (values == null || values.length != 3) {
                return false;
            }

            signParam = PkiCryptoParam.builder()
                    .algo(signType.name())
                    .msg(values[0])
                    .msgEncode(EncodeType.BASE64URL)
                    .encMsg(values[1])
                    .encMsgEncode(EncodeType.BASE64URL)
                    .strPublicKey(publicKey)
                    .keyEncode(EncodeType.BASE64URL)
                    .build();

            return cryptoService.verifySign(signParam);
        } finally {
            if (signParam != null) {
                signParam.clear();
            }

            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }
}
