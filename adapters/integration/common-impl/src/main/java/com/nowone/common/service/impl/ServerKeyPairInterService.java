package com.nowone.common.service.impl;

import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.util.Base64Util;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.inter.ShareServerKeyInterService;
import java.security.PrivateKey;
import java.security.PublicKey;
import org.springframework.stereotype.Service;

/**
 * ServerKey의 암호화 PKI
 */
@Service("serverKeyPairInterService")
public class ServerKeyPairInterService implements KeyPairService {

    protected final ShareServerKeyInterService shareServerKeyInterService;

    public ServerKeyPairInterService(ShareServerKeyInterService shareServerKeyInterService) {
        this.shareServerKeyInterService = shareServerKeyInterService;
    }

    @Override
    public String publicToBase64() {

        ShareServerKey.DTO dto = shareServerKeyInterService.getEncrypt();

        return Base64Util.base64UrlToBase64(dto.getPublicKey());
    }

    @Override
    public PublicKey getPublicKey() {
        ShareServerKey.DTO dto = shareServerKeyInterService.getEncrypt();

        return shareServerKeyInterService.toKeyPair(dto).getPublic();
    }

    @Override
    public PrivateKey getPrivateKey() {
        ShareServerKey.DTO dto = shareServerKeyInterService.getEncrypt();

        return shareServerKeyInterService.toKeyPair(dto).getPrivate();
    }
}
