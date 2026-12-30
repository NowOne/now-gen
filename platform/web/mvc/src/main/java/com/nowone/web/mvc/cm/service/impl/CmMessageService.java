/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.web.mvc.cm.service.impl;

import com.nowone.cm.exception.CmException;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.LocaleResolver;

@Service("cmMessageService")
public class CmMessageService implements CmMessages {

    protected final MessageSource messageSource;

    protected final LocaleResolver localeResolver;

    public CmMessageService(MessageSource messageSource, LocaleResolver localeResolver) {
        this.messageSource = messageSource;
        this.localeResolver = localeResolver;
    }

    @Override
    public String i18n(String msgCode, HttpServletRequest request) {
        return this.i18n(msgCode, null, request);
    }

    @Override
    public String i18n(String msgCode, String[] args, HttpServletRequest request) {
        Locale locale = getLocale(request);
        return this.i18n(msgCode, args, locale);
    }

    @Override
    public String i18n(CmException e, HttpServletRequest request) {
        return this.i18n(e.getMsgNameId(), e.getMsgId(), e.getMsgArgs(), getLocale(request));
    }

    @Override
    public Locale getLocale(HttpServletRequest request) {
        return localeResolver.resolveLocale(request);
    }

    @Override
    public String i18n(String msgNameId, String msgId, String[] args, Locale locale) {

        String transMsg = messageSource.getMessage(msgId, args, msgId, locale);
        if (msgNameId != null && !msgNameId.isBlank()) {
            // 필드 이름이 있을 경우

            String nameMsg = i18n(msgNameId, null, locale);

            transMsg = transMsg.replace(msgNameId, nameMsg);
        }

        return transMsg;
    }

    @Override
    public String i18n(String msgId, Locale locale) {
        return this.i18n(msgId, null, locale);
    }

    @Override
    public String i18n(String msgId, String[] args, Locale locale) {
        return messageSource.getMessage(msgId, args, msgId, locale);
    }

    @Override
    public String i18n(String msgId, String[] args, String defaultMessage, Locale locale) {

        if (msgId == null) {
            return defaultMessage;
        }

        return messageSource.getMessage(msgId, args, defaultMessage, locale);
    }
}
