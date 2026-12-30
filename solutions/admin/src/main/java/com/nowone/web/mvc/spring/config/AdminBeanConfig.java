package com.nowone.web.mvc.spring.config;

import com.nowone.cm.context.BeanSelector;
import com.nowone.web.cm.http.action.HtmlAction;
import com.nowone.web.mvc.cm.http.action.MenuHtmlAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AdminBeanConfig.AdminActions.class)
public class AdminBeanConfig {

    @ConfigurationProperties("bean.admin")
    public record AdminActions(
            @DefaultValue("defaultAdminTemplateHtmlHttpAction")
            String templateAction) {}

    @Bean(name = "adminHttpModelService")
    protected HttpModelService adminHttpModelService(
            @Qualifier("defaultAdminHttpModelService") HttpModelService defaultAdminHttpModelService) {
        return defaultAdminHttpModelService;
    }

    @Bean(name = "adminTemplateHtmlHttpAction")
    MenuHtmlAction adminTemplateHtmlHttpAction(Map<String, MenuHtmlAction> actions, AdminActions adminActions) {
        return BeanSelector.select(actions, adminActions.templateAction(), MenuHtmlAction.class);
    }

    @Bean(name = "pageTemplateHtmlHttpAction")
    protected HtmlAction pageTemplateHtmlHttpAction(
            @Qualifier("defaultPageTemplateHtmlHttpAction") HtmlAction pageTemplateHtmlHttpAction) {
        return pageTemplateHtmlHttpAction;
    }
}
