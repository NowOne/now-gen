package com.nowone.share.starter;

import com.nowone.cm.event.EventHistoryService;
import com.nowone.share.service.event.ShareConfigEventListener;
import com.nowone.share.service.event.ShareGroupEventListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ShareBeanConfig {

    @Bean
    protected ShareConfigEventListener shareConfigEventListener(EventHistoryService eventHistoryService) {
        return new ShareConfigEventListener(eventHistoryService);
    }

    @Bean
    protected ShareGroupEventListener shareGroupEventListener(EventHistoryService eventHistoryService) {
        return new ShareGroupEventListener(eventHistoryService);
    }
}
