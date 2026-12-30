/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.web.mvc.spring.exception;

import com.nowone.web.mvc.cm.service.CmMessages;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 기존 API 패키지에 REST 오류 응답을 적용한다. */
@RestControllerAdvice(basePackages = "com.nowone.web.api")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalErrorRestExceptionHandler extends AbstractGlobalRestExceptionHandler {

    // private final Logger log = LoggerFactory.getLogger(this.getClass());

    public GlobalErrorRestExceptionHandler(CmMessages messageService) {
        super(messageService);
    }
}
