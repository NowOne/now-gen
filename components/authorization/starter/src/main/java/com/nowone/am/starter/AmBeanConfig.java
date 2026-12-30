package com.nowone.am.starter;

import com.nowone.am.persistence.AmRoleSubjectRepository;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmPermSubjectService;
import com.nowone.am.service.AmResourceService;
import com.nowone.am.service.AmRoleSubjectService;
import com.nowone.am.service.event.AmPermEventListener;
import com.nowone.am.service.event.AmPermHashEventListener;
import com.nowone.am.service.event.AmPermHashListEventListener;
import com.nowone.am.service.event.AmPermSubjectCondEventListener;
import com.nowone.am.service.event.AmPermSubjectEventListener;
import com.nowone.am.service.event.AmResourceEventListener;
import com.nowone.am.service.event.AmRoleEventListener;
import com.nowone.am.service.event.AmRolePermEventListener;
import com.nowone.am.service.event.AmRoleSubjectEventListener;
import com.nowone.cm.context.BeanSelector;
import com.nowone.cm.event.EventHistoryService;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration(proxyBeanMethods = false)
public class AmBeanConfig {

    @Bean
    @Primary
    AmRoleSubjectRepository amRoleSubjectRepository(
            Map<String, AmRoleSubjectRepository> beanRepos,
            @Value("${bean.am.rolesubject.repository:amRoleSubjectJPAdapterRepository}") String name) {
        return BeanSelector.select(beanRepos, name, AmRoleSubjectRepository.class);
    }

    @Bean
    protected AmPermEventListener amPermEventListener(
            EventHistoryService eventHistoryService, AmCacheInvalidationService amCacheInvalidationService) {
        return new AmPermEventListener(eventHistoryService, amCacheInvalidationService);
    }

    @Bean
    protected AmPermHashEventListener amPermHashEventListener(
            EventHistoryService eventHistoryService,
            AmCacheInvalidationService amCacheInvalidationService,
            AmPermHashService amPermHashService) {
        return new AmPermHashEventListener(eventHistoryService, amCacheInvalidationService, amPermHashService);
    }

    @Bean
    protected AmPermHashListEventListener amPermHashListEventListener(
            EventHistoryService eventHistoryService, AmCacheInvalidationService amCacheInvalidationService) {
        return new AmPermHashListEventListener(eventHistoryService, amCacheInvalidationService);
    }

    @Bean
    protected AmPermSubjectEventListener amPermSubjectEventListener(
            AmPermSubjectService amPermSubjectService, AmCacheInvalidationService amCacheInvalidationService) {
        return new AmPermSubjectEventListener(amPermSubjectService, amCacheInvalidationService);
    }

    @Bean
    protected AmPermSubjectCondEventListener amPermSubjectCondEventListener(
            AmCacheInvalidationService amCacheInvalidationService) {
        return new AmPermSubjectCondEventListener(amCacheInvalidationService);
    }

    @Bean
    protected AmResourceEventListener amResourceEventListener(
            EventHistoryService eventHistoryService,
            AmResourceService amResourceService,
            AmCacheInvalidationService amCacheInvalidationService,
            AmPermHashService amPermHashService) {
        return new AmResourceEventListener(
                eventHistoryService, amResourceService, amCacheInvalidationService, amPermHashService);
    }

    @Bean
    protected AmRoleEventListener amRoleEventListener(
            EventHistoryService eventHistoryService, AmCacheInvalidationService amCacheInvalidationService) {
        return new AmRoleEventListener(eventHistoryService, amCacheInvalidationService);
    }

    @Bean
    protected AmRolePermEventListener amRolePermEventListener(
            EventHistoryService eventHistoryService,
            AmCacheInvalidationService amCacheInvalidationService,
            AmRoleSubjectService amRoleSubjectService) {
        return new AmRolePermEventListener(eventHistoryService, amCacheInvalidationService, amRoleSubjectService);
    }

    @Bean
    protected AmRoleSubjectEventListener amRoleSbujectEventListener(
            EventHistoryService eventHistoryService,
            AmCacheInvalidationService amCacheInvalidationService,
            AmRoleSubjectService amRoleSubjectService) {
        return new AmRoleSubjectEventListener(eventHistoryService, amCacheInvalidationService, amRoleSubjectService);
    }
}
