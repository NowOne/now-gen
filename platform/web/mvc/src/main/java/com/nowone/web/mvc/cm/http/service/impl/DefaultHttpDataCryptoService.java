package com.nowone.web.mvc.cm.http.service.impl;

import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoService;
import org.springframework.stereotype.Service;

@Service("defaultHttpDataCryptoService")
public class DefaultHttpDataCryptoService extends AbstractHttpDataCryptoService {

    public DefaultHttpDataCryptoService(CryptoService cryptoService) {
        super(cryptoService);
    }
}
