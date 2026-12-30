package com.nowone.web.mvc.spring.config;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.jasypt.impl.JasyptStringEncryptor;
import com.nowone.cm.crypto.key.InitKeyService;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.key.impl.PropertyStaticKey;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.KeyPairCryptor;
import com.nowone.cm.crypto.service.PortableKeyCryptor;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultKeyPairCryptor;
import com.nowone.cm.crypto.service.impl.DefaultPortableKeyCryptor;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.passwd.IPasswordEncoder;
import com.nowone.cm.passwd.PasswordEncoderFactory;
import com.nowone.cm.passwd.impl.DefaultPasswordEncoder;
import com.nowone.cm.passwd.impl.DefaultPasswordEncoderFactory;
import com.nowone.web.cm.service.WebScriptCrypto;
import com.nowone.web.cm.service.impl.DefaultWebScriptCrypto;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration("cryptoConfig")
public class CryptoConfig {

    private final String bdskflprp; // static yeks

    private final String yeksthash; // static yeks

    private final String bdskisv; // static bdskisv

    private final String cryptoType; // 암호화 library 유형

    public CryptoConfig(
            @Value("${custapp.bdskflprp:}") String bdskflprp,
            @Value("${custapp.yeksthash:}") String yeksthash,
            @Value("${custapp.bdskisv:}") String bdskisv,
            @Value("${custapp.crypto.type:bc}") String cryptoType) {

        this.bdskflprp = bdskflprp;
        this.yeksthash = yeksthash;
        this.bdskisv = bdskisv;
        this.cryptoType = cryptoType;
    }

    /**
     * 암호호 모듈 설정
     * @return
     */
    @Bean(name = "defaultCryptoService")
    protected CryptoService defaultCryptoService() {

        return new BouncyCastleCryptoService();
    }

    @Bean(name = "defalutInitKeyService")
    InitKeyService defalutInitKeyService() {
        return new SecretInitKeyService(defaultCryptoService(), bdskisv, CryptoEnum.BlockType.ARIA_GCM_NOPAD);
    }

    @Bean(name = "defaultStaticKey")
    StaticKey defaultStaticKey() {
        String algo = CryptoEnum.BLOCK_ARIA_GCM_NOPAD;
        InitKeyService initKeyService = defalutInitKeyService();
        byte[] initKey = initKeyService.decrypt(yeksthash);
        return new PropertyStaticKey(algo, initKey);
        // return new PropertyStaticKey(alg, initKeyService.decrypt(yeksthash));
    }

    @Bean(name = "defaultStaticKeyCryptor")
    StaticKeyCryptor defaultStaticKeyCryptor() {
        return new DefaultStaticKeyCryptor(defaultCryptoService(), defaultStaticKey());
    }

    @Bean(name = "defaultPortableKeyCryptor")
    PortableKeyCryptor defaultPortableKeyCryptor() {
        return new DefaultPortableKeyCryptor(defaultCryptoService(), defalutInitKeyService());
    }

    @Bean(name = "defaultWebScriptCrypto")
    WebScriptCrypto defaultWebScriptCrypto() {
        return new DefaultWebScriptCrypto(defaultCryptoService());
    }

    @Bean(name = "defaultKeyPairCryptor")
    KeyPairCryptor defaultKeyPairCryptor() {
        return new DefaultKeyPairCryptor(defaultStaticKeyCryptor());
    }

    /**
     * password encoder Factory 예제
     */
    @Bean(name = "defaultPasswordEncoderFactory")
    PasswordEncoderFactory passwordEncoderFactory() {

        IPasswordEncoder passwordEncoder = new DefaultPasswordEncoder(defaultCryptoService());

        PasswordEncoderFactory passwordEncodeFacctory = new DefaultPasswordEncoderFactory(passwordEncoder);

        return passwordEncodeFacctory;
    }

    @Bean(name = "jasyptStringEncryptor")
    protected StringEncryptor stringEncryptor() {
        return new JasyptStringEncryptor(defaultStaticKeyCryptor());
    }
}
