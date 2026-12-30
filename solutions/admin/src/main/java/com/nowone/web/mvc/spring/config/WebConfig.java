package com.nowone.web.mvc.spring.config;

import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.web.mvc.cm.filter.impl.CmCryptoHttpFilter;
import com.nowone.web.mvc.cm.filter.impl.CmCspFilter;
import com.nowone.web.mvc.cm.filter.impl.CmPayloadSizeLimitFilter;
import com.nowone.web.mvc.cm.filter.impl.CmRequestContextFilter;
import com.nowone.web.mvc.cm.http.service.HttpDataCryptoService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

@Configuration("webConfig")
public class WebConfig {

    @Bean
    protected FilterRegistrationBean<CmPayloadSizeLimitFilter> payloadSizeLimitFilter(
            @Value("${http.payload.size.limit:5}") long maxAllowSize) {
        FilterRegistrationBean<CmPayloadSizeLimitFilter> registrationBean = new FilterRegistrationBean<>();

        registrationBean.setFilter(new CmPayloadSizeLimitFilter(maxAllowSize));
        // registrationBean.addUrlPatterns("/api/*"); // /api/ 하위 경로에만 필터 적용
        registrationBean.setOrder(1); // 필터 실행 순서 (낮을수록 먼저 실행)

        return registrationBean;
    }

    @Bean
    protected FilterRegistrationBean<CmCspFilter> cspFilter(@Value("${http.csp.header:}") String cspSetting) {
        FilterRegistrationBean<CmCspFilter> registrationBean = new FilterRegistrationBean<>();

        registrationBean.setFilter(new CmCspFilter(cspSetting));
        // registrationBean.addUrlPatterns("/api/*"); // /api/ 하위 경로에만 필터 적용
        registrationBean.setOrder(1); // 필터 실행 순서 (낮을수록 먼저 실행)

        return registrationBean;
    }

    @Bean
    FilterRegistrationBean<CmRequestContextFilter> tenantFilterRegistration() {
        FilterRegistrationBean<CmRequestContextFilter> reg = new FilterRegistrationBean<>();
        reg.setFilter(new CmRequestContextFilter());
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE + 1);
        return reg;
    }

    protected String[] getCryptoFilterUrlPatterns() {
        return new String[] {"/api/*", "/graphql"};
    }

    /**
     * 대칭키 암호화 햬제 필터 설정
     * @return
     */
    @Bean
    FilterRegistrationBean<CmCryptoHttpFilter> commonCryptoHttpFilterRegistrationBean(
            CryptoService cryptoService,
            HttpDataCryptoService httpDataCryptoService,
            @Qualifier("serverKeyPairService") KeyPairService keyPairService,
            @Value("${ssx.graphql.enc:false}") boolean checkGraphQLEnc) {

        FilterRegistrationBean<CmCryptoHttpFilter> filterRegBean = new FilterRegistrationBean<>();
        filterRegBean.setFilter(
                new CmCryptoHttpFilter(cryptoService, httpDataCryptoService, keyPairService, checkGraphQLEnc));
        filterRegBean.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);

        filterRegBean.addUrlPatterns(getCryptoFilterUrlPatterns());

        return filterRegBean;
    }
}
