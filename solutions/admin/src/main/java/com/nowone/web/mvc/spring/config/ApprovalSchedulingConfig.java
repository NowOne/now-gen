package com.nowone.web.mvc.spring.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnClass(name = "com.nowone.approval.service.impl.ApprovalWorker")
@ConditionalOnProperty(name = "now.approval.worker.enabled", havingValue = "true")
public class ApprovalSchedulingConfig {}
