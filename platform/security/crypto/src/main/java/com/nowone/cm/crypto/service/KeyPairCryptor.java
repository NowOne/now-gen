package com.nowone.cm.crypto.service;

import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;

/**
 * PKI의 PrivateKey를 DEK로 암복호화
 */
public interface KeyPairCryptor {

    KeyPair toKeyPair(String encPublicKey, String encPrivateKey);

    PublicKey toPublicKey(String encPublicKey);

    PrivateKey toPrivateKey(String encPrivateKey);

    String toStr(PublicKey publicKey);

    String toStr(PrivateKey privateKey);

    void clear();
}
