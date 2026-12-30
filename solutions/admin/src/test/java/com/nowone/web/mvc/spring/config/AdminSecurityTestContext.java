package com.nowone.web.mvc.spring.config;

import static org.mockito.Mockito.mock;

import com.nowone.am.inter.AmModelInterService;
import com.nowone.am.inter.impl.DefaultAmAccessChecker;
import com.nowone.am.inter.impl.GqlAmAccessChecker;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmResourceService;
import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.http.service.HttpLoginFailService;
import com.nowone.cm.http.service.HttpLoginSuccessService;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.cm.service.LogDataService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.common.inter.PasswordInterService;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.common.inter.TwoFactorInterService;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.ct.inter.CtInterService;
import com.nowone.ct.inter.CtModelInterService;
import com.nowone.web.cm.service.WebScriptCrypto;
import com.nowone.web.mvc.cm.service.impl.CmMessageService;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Import;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.FixedLocaleResolver;

/** 관리자 MVC 테스트에서 운영 보안 설정과 두 AM 판정기를 실제 빈 이름으로 조립한다. */
public final class AdminSecurityTestContext {
    private AdminSecurityTestContext() {}

    @TestConfiguration(proxyBeanMethods = false)
    @Import(ClientConfig.class)
    static class ClientConfiguration {}

    /** 보안 설정이 사용하는 업무·인증 서비스를 대체해 DB와 외부 서버 없이 필터와 인가를 검증한다. */
    public static void register(AnnotationConfigWebApplicationContext context) {
        context.register(
                ClientConfiguration.class,
                SecurityConfig.class,
                EventListenerConfig.class,
                DefaultAmAccessChecker.class,
                GqlAmAccessChecker.class);
        context.addBeanFactoryPostProcessor(beanFactory -> {
            beanFactory.registerSingleton(MessageSource.class.getName(), new StaticMessageSource());
            beanFactory.registerSingleton(LocaleResolver.class.getName(), new FixedLocaleResolver(Locale.KOREAN));
            for (Class<?> type : List.of(
                    CtModelInterService.class,
                    CtInterService.class,
                    LogDataService.class,
                    SchemaInterService.class,
                    ErrorMsgService.class,
                    CmMessageService.class,
                    WebScriptCrypto.class,
                    KeyPairService.class,
                    LoginInterService.class,
                    LoginSessionInterService.class,
                    PasswordInterService.class,
                    TwoFactorInterService.class,
                    UserInfoInterService.class,
                    HttpLoginSuccessService.class,
                    HttpLoginFailService.class,
                    LoggedInfoService.class,
                    AmResourceService.class,
                    AmModelInterService.class,
                    AmPermHashService.class)) {
                beanFactory.registerSingleton(type.getName(), mock(type));
            }
        });
    }
}
