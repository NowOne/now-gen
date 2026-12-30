package com.nowone.web.mvc.spring.config.bean;

import com.nowone.cm.action.InterAction;
import com.nowone.cm.action.support.ConsoleInterAction;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoginSuccessService;
import com.nowone.common.action.PasswordGenCmAction;
import com.nowone.common.action.impl.DefaultPasswordGenCmAction;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.web.mvc.spring.security.SecurityAuthenticationProvider;
import com.nowone.web.mvc.spring.security.SecurityUserDetails;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

@Configuration(proxyBeanMethods = false)
public class LoginBeanConfig {
    /** SNS 콜백은 폼 인증 필터를 거치지 않으므로 세션 교체를 마친 뒤 직접 인증 정보를 보존한다. */
    @Bean
    @Primary
    HttpLoginSuccessService adminLoginSuccessService(
            @Qualifier("defaultHttpLoginSuccessService") HttpLoginSuccessService defaultHttpLoginSuccessService) {
        HttpSessionSecurityContextRepository repository = new HttpSessionSecurityContextRepository();
        repository.setAllowSessionCreation(false);
        return (user, request, response, sid) -> {
            CmUserInfo account = defaultHttpLoginSuccessService.handle(user, request, response, sid);
            if (response != null && CmConst.AuthMethod.ALK.equals(request.getAttribute("AUTH_TYPE"))) {
                List<GrantedAuthority> roles = SecurityAuthenticationProvider.grantedAuthorities(
                        account, SecurityAuthenticationProvider.DEFAULT_ROLE_PREFIX);
                SecurityUserDetails principal = new SecurityUserDetails(account, "", roles);
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, "", roles));
                repository.saveContext(context, request, response);
            }
            return account;
        };
    }

    /**
     * 정책에 따라 커스텀 필요
     * @return
     */
    @Bean("adminChangePwAfterAction")
    InterAction adminChangePwAfterAction() {
        return new ConsoleInterAction();
    }

    /**
     * 자동 초기화에 사용할 생성기를 등록한다. 생성기가 임시 비밀번호의 강도를 책임진다.
     */
    @Bean("defaultPasswordGenCmAction")
    PasswordGenCmAction defaultPasswordGenCmAction(UserInfoInterService userInfoInterService) {
        return new DefaultPasswordGenCmAction(userInfoInterService);
    }
}
