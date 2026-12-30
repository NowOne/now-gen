package com.nowone.cm.dto;

import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;

public class KeyPairInfo implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private String kid;

    private KeyPair keyPair;

    public KeyPairInfo(KeyPair keyPair, String kid) {
        this.keyPair = keyPair;
        this.kid = kid;
    }

    public KeyPair getKeyPair() {
        return this.keyPair;
    }

    public String getKid() {
        return kid;
    }

    public PublicKey getPublic() {
        return keyPair.getPublic();
    }

    public PrivateKey getPrivate() {
        return keyPair.getPrivate();
    }
}
