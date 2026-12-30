package com.nowone.web.mvc.spring.config;

import com.nowone.cm.sns.service.OauthSnsAuthService;
import com.nowone.cm.sns.service.SnsServiceFactory;
import com.nowone.cm.sns.service.impl.GoogleOIDCSnsAuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.ServletListenerRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.util.HttpSessionMutexListener;

/**
 * properties 암호화한 파일을 복호화 한다.
 * @author nowone
 *
 */
// @ConditionalOnProperty(prefix = "nowone.sns", name = "use", havingValue = "true", matchIfMissing = false)
@Configuration("snsConfig")
public class SnsConfig {

    private final String ssoServerUrl;

    private final String snsResultUrl;

    private final String googleClientId;

    private final String googleClientSecret;

    public SnsConfig(
            @Value("${sns.openid.issuer:http://localhost:8021}") String ssoServerUrl,
            @Value("${sns.sso.sns.result.url:/cm/sns/result/}") String snsResultUrl,
            @Value("${sns.google.client.id:}") String googleClientId,
            @Value("${sns.google.client.secret:}") String googleClientSecret) {
        this.ssoServerUrl = ssoServerUrl;
        this.snsResultUrl = snsResultUrl;
        this.googleClientId = googleClientId;
        this.googleClientSecret = googleClientSecret;
    }

    @Bean(name = "snsServiceFactory")
    protected SnsServiceFactory snsServiceFactory() {

        String redirectUrlPrefix = ssoServerUrl + snsResultUrl;

        SnsServiceFactory snsServiceFactory = new SnsServiceFactory();

        OauthSnsAuthService googleSnsAuthService =
                new GoogleOIDCSnsAuthService(googleClientId, googleClientSecret, redirectUrlPrefix);
        snsServiceFactory.put(googleSnsAuthService);

        return snsServiceFactory;
    }

    /** 동일 backing 세션의 서로 다른 wrapper도 공유하는 로컬 잠금을 게시한다. */
    @Bean
    public ServletListenerRegistrationBean<HttpSessionMutexListener> httpSessionMutexListener() {
        return new ServletListenerRegistrationBean<>(new HttpSessionMutexListener());
    }
}
