package com.nowone.cm.token.jwt.impl;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.token.jwt.JwkGenerator;
import com.nowone.cm.token.jwt.constant.JwtConst;
import com.nowone.cm.util.Base64Util;
import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class RSAJwkGenerator implements JwkGenerator {

    private String toUnsignedBase64Url(BigInteger value) {
        if (value.signum() <= 0) {
            throw new CmException(new IllegalArgumentException("Positive RSA parameter required"));
        }
        byte[] bytes = value.toByteArray();
        // 양수의 부호 보존용 0 한 바이트만 제거하며 본문 바이트는 그대로 보존한다.
        if (bytes.length > 1 && bytes[0] == 0) {
            bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
        }
        return Base64Util.toBase64Url(bytes);
    }

    protected BigInteger getPositiveBigInteger(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Unsigned Base64URL integer required");
        }
        BigInteger result = new BigInteger(1, Base64Util.decodeUrl(value));
        if (result.signum() <= 0) {
            throw new IllegalArgumentException("Positive RSA parameter required");
        }
        return result;
    }

    /**
     * RSA 공개키를 unsigned Base64urlUInt n/e를 가진 독립 JWK 맵으로 변환한다.
     */
    @Override
    public Map<String, String> toJwk(PublicKey publicKey, String kid, String use, String alg) {
        if (publicKey == null) {
            return null;
        }

        Map<String, String> keyMap = new HashMap<String, String>();

        if (kid != null) {
            keyMap.put(JwtConst.JWK_KID, kid);
        }

        if (alg != null) {
            keyMap.put(JwtConst.JWK_ALG, alg);
        }

        if (use != null) {
            keyMap.put(JwtConst.JWK_USE, use);
        }

        if (!(publicKey instanceof RSAPublicKey rsaPublicKey)) {
            throw new CmException(new IllegalArgumentException("RSA public key required"));
        }

        keyMap.put(JwtConst.JWK_KTY, "RSA");
        keyMap.put(JwtConst.JWK_N, toUnsignedBase64Url(rsaPublicKey.getModulus()));
        keyMap.put(JwtConst.JWK_E, toUnsignedBase64Url(rsaPublicKey.getPublicExponent()));

        return keyMap;
    }

    @Override
    public PublicKey toPublicKey(Map<String, String> map) {
        try {
            if (!"RSA".equals(map.get(JwtConst.JWK_KTY))) {
                throw new IllegalArgumentException("RSA kty required");
            }
            RSAPublicKeySpec spec = new RSAPublicKeySpec(
                    getPositiveBigInteger(map.get(JwtConst.JWK_N)), getPositiveBigInteger(map.get(JwtConst.JWK_E)));

            KeyFactory factory = KeyFactory.getInstance("RSA");

            return (RSAPublicKey) factory.generatePublic(spec);
        } catch (Exception e) {
            throw new CmException(e);
        }
    }
}
