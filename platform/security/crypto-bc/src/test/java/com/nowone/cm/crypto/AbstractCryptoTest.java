package com.nowone.cm.crypto;

import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;

public abstract class AbstractCryptoTest {

    protected CryptoService getCryptoService() {
        return new BouncyCastleCryptoService();
    }
}
