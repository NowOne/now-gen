package com.nowone.web.mvc.spring.security;

import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.passwd.impl.DefaultPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Spring security에서 사용할 PasswordEncoder
 * @author nowone
 *
 */
public class SecurityPasswordEncoder extends DefaultPasswordEncoder implements PasswordEncoder {

    public SecurityPasswordEncoder() {
        super();
    }

    public SecurityPasswordEncoder(CryptoService cryptoService) {
        super(cryptoService);
    }

    public SecurityPasswordEncoder(CryptoService cryptoService, String algorithm) {
        super(cryptoService, algorithm);
    }
}
