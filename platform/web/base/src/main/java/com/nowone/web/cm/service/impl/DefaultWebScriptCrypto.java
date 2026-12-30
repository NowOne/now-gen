package com.nowone.web.cm.service.impl;

import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.web.cm.service.abst.AbstractWebScriptCrypto;

public class DefaultWebScriptCrypto extends AbstractWebScriptCrypto {

    public DefaultWebScriptCrypto(CryptoService cryptoService) {
        this(cryptoService, null, null);
    }

    public DefaultWebScriptCrypto(CryptoService cryptoService, String pkiAlgo, String blockAlgo) {
        super(cryptoService, pkiAlgo, blockAlgo);
    }
}
