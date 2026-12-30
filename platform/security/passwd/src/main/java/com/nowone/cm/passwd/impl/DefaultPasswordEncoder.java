package com.nowone.cm.passwd.impl;

import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.passwd.abst.AbstractPasswordEncoder;

public class DefaultPasswordEncoder extends AbstractPasswordEncoder {

    public DefaultPasswordEncoder() {
        super();
    }

    public DefaultPasswordEncoder(CryptoService cryptoService) {
        super(cryptoService);
    }

    public DefaultPasswordEncoder(CryptoService cryptoService, String algorithm) {
        super(cryptoService, algorithm);
    }

    public DefaultPasswordEncoder(CryptoService cryptoService, String algorithm, String format) {
        super(cryptoService, algorithm, format);
    }

    public DefaultPasswordEncoder(
            CryptoService cryptoService, String algorithm, String format, boolean isCaseSensitive) {
        super(cryptoService, algorithm, format, isCaseSensitive);
    }
}
