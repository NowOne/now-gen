package com.nowone.common.service.impl;

import com.nowone.cm.crypto.service.KeyPairCryptor;
import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.Base64Util;
import com.nowone.share.inter.SharePersistCacheInterService;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service("defaultKeyPairInterService")
public class DefaultKeyPairInterService implements KeyPairService {

    protected final SharePersistCacheInterService sharePersistCacheInterService;

    protected final KeyPairCryptor keyPairCryptor;

    protected final long ttlMillis; // ttl miliseconds

    protected String groupId = "COMMON";
    protected String publicId = "CMM_PUB_KEY";
    protected String privateId = "CMM_PRI_KEY";

    public DefaultKeyPairInterService(
            SharePersistCacheInterService sharePersistCacheInterService,
            KeyPairCryptor keyPairCryptor,
            @Value("${http.param.persist.cache.ttlseconds:600}") long ttlSeconds) {
        this.sharePersistCacheInterService = sharePersistCacheInterService;
        this.keyPairCryptor = keyPairCryptor;

        if (ttlSeconds < 1) {
            ttlSeconds = 600L;
        }

        this.ttlMillis = ttlSeconds * 1000;
    }

    /**
     * 공개키 비밀키를 생성한다.
     * @return
     */
    protected KeyPair generateKeyPair() {

        try {
            SecureRandom secureRandom = new SecureRandom();
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");

            keyPairGenerator.initialize(2048, secureRandom);

            return keyPairGenerator.genKeyPair();

        } catch (NoSuchAlgorithmException e) {
            throw new CmException(e);
        }
    }

    protected String genAndSave(boolean isPrivate) {

        KeyPair keyPair = generateKeyPair();

        String pubStr = keyPairCryptor.toStr(keyPair.getPublic());
        String priStr = keyPairCryptor.toStr(keyPair.getPrivate());

        sharePersistCacheInterService.set(groupId, publicId, pubStr, ttlMillis);
        sharePersistCacheInterService.set(groupId, privateId, priStr, ttlMillis);

        if (isPrivate) {
            return priStr;
        }

        return pubStr;
    }

    @Override
    public String publicToBase64() {
        String pubStr = sharePersistCacheInterService.get(groupId, publicId);

        if (pubStr == null) {
            pubStr = genAndSave(false);
        }

        return Base64Util.base64UrlToBase64(pubStr);
    }

    @Override
    public PublicKey getPublicKey() {
        String pubStr = sharePersistCacheInterService.get(groupId, publicId);

        if (pubStr == null) {
            pubStr = genAndSave(true);
        }
        return keyPairCryptor.toPublicKey(pubStr);
    }

    @Override
    public PrivateKey getPrivateKey() {
        String priStr = sharePersistCacheInterService.get(groupId, privateId);

        if (priStr == null) {
            priStr = genAndSave(true);
        }

        return keyPairCryptor.toPrivateKey(priStr);
    }
}
