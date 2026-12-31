package com.nowone.web.mvc.spring.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** CMS를 설치하고 워커를 명시적으로 켠 서버에서만 기존 예약 작업을 구동한다. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnClass(name = "com.nowone.cms.service.worker.CmsContentPubEventWorker")
@ConditionalOnProperty(name = "now.cms.pub-event.worker.enabled", havingValue = "true")
public class CmsSchedulingConfig {}
