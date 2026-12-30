package com.nowone.web.mvc.spring.config;

import com.nowone.cm.constant.CmParam;
import com.nowone.common.inter.LoginSessionInterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.security.web.session.HttpSessionDestroyedEvent;

@Configuration("eventListenerConfig")
public class EventListenerConfig {

    private static final Logger LOG = LoggerFactory.getLogger(EventListenerConfig.class);
    private final LoginSessionInterService loginSessionInterService;

    public EventListenerConfig(LoginSessionInterService loginSessionInterService) {
        this.loginSessionInterService = loginSessionInterService;
    }

    /** HTTP 세션 소멸 시 연결된 접속을 종료한다. */
    @EventListener
    public void sessionDestroyed(HttpSessionDestroyedEvent event) {
        try {
            loginSessionInterService.close((String) event.getSession().getAttribute(CmParam.SID));
        } catch (RuntimeException failure) {
            LOG.warn("소멸된 세션의 접속 종료 실패 type={}", failure.getClass().getSimpleName());
        }
    }
}
