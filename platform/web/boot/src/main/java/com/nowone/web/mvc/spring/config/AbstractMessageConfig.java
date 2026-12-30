/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.web.mvc.spring.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.support.ResourceBundleMessageSource;

/**
 * 웹 공통 메시지 번들의 기본 설정이다.
 * 한국어·영어 {@code messages/message}, {@code messages/message-error}의 기준은
 * {@code now-cm-webmvc-boot}이며, {@code now-cm-web}의 동명 번들은 호환용으로 키와 값을 동일하게 유지한다.
 */
public abstract class AbstractMessageConfig {

    @Value("${spring.messages.basename:messages/message, messages/message-error}")
    protected String[] baseNames;

    @Value("${spring.messages.encoding:UTF-8}")
    protected String encoding;

    // @Bean
    MessageSource messageSource() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasenames(baseNames);
        // messageSource.setBasenames("messages/message", "messages/message-error");
        messageSource.setDefaultEncoding(encoding);
        return messageSource;
    }
}
