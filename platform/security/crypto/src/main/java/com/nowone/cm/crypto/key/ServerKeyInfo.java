/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.key;

import java.io.Serializable;
import java.security.PublicKey;

/**
 * 서버에서 보내준 공개키 정보
 * @author nowone
 *
 */
public class ServerKeyInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 서버 공개키 */
    private PublicKey publicKey = null;

    /** 서버 공개키 아이디 */
    private String kid = null;

    private String alg;

    private String use;

    public ServerKeyInfo(PublicKey publicKey, String kid) {
        this(publicKey, kid, "RSA", "enc");
    }

    public ServerKeyInfo(PublicKey publicKey, String keyId, String alg, String use) {
        this.publicKey = publicKey;
        this.kid = keyId;
        this.alg = alg;
        this.use = use;
    }

    public PublicKey getPublicKey() {
        return publicKey;
    }

    public String getKid() {
        return kid;
    }

    public String getAlg() {
        return alg;
    }

    public String getUse() {
        return use;
    }
}
