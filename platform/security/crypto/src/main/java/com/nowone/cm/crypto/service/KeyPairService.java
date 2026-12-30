package com.nowone.cm.crypto.service;

import java.security.PrivateKey;
import java.security.PublicKey;

/**
 * privateKey publickey를 관리한다.
 * Resource(name="${bean.key.pair.service:defaultKeyPairService}")
 */
public interface KeyPairService {

    String publicToBase64();

    PublicKey getPublicKey();

    PrivateKey getPrivateKey();
}
