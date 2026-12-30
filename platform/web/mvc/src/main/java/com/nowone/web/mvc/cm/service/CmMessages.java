package com.nowone.web.mvc.cm.service;

import com.nowone.cm.exception.CmException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;

/** 요청이나 명시한 언어에 맞춰 화면과 오류 메시지를 조회한다. */
public interface CmMessages {
    String i18n(String msgCode, HttpServletRequest request);

    String i18n(String msgCode, String[] args, HttpServletRequest request);

    String i18n(CmException e, HttpServletRequest request);

    Locale getLocale(HttpServletRequest request);

    String i18n(String msgNameId, String msgId, String[] args, Locale locale);

    String i18n(String msgId, Locale locale);

    String i18n(String msgId, String[] args, Locale locale);

    String i18n(String msgId, String[] args, String defaultMessage, Locale locale);
}
