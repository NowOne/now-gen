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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ControllerAdvice;

@ControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalErrorExceptionHandler extends AbstractGlobalExceptionHandler {

    // private final Logger log = LoggerFactory.getLogger(this.getClass());

    public GlobalErrorExceptionHandler(
            CmMessages messageService,
            @Value("${main.js.version:2.0.0}") String mainJsVersion,
            @Value("${main.file.version:202502200001}") String mainFileVersion,
            @Value("${ext.js.version:}") String extJsVersion,
            @Value("${html.error.default:error/error}") String errorDefaultHtml) {
        super(messageService, mainJsVersion, mainFileVersion, extJsVersion, errorDefaultHtml);
    }
}
