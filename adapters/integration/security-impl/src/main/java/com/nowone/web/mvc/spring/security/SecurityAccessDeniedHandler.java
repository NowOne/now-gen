package com.nowone.web.mvc.spring.security;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.web.mvc.spring.security.util.SecurityLoginUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.web.servlet.LocaleResolver;

public class SecurityAccessDeniedHandler extends AbstractSecurityErrorResponse implements AccessDeniedHandler {
    private final Logger logger = LoggerFactory.getLogger(SecurityAccessDeniedHandler.class);

    private final String errorUrl;

    protected final MessageSource messageSource;

    protected final LocaleResolver localeResolver;

    public SecurityAccessDeniedHandler(MessageSource messageSource, LocaleResolver localeResolver, String errorUrl) {
        this(messageSource, localeResolver, errorUrl, null);
    }

    public SecurityAccessDeniedHandler(
            MessageSource messageSource, LocaleResolver localeResolver, String errorUrl, String graphqlUrl) {
        super(graphqlUrl);
        this.messageSource = messageSource;
        this.localeResolver = localeResolver;
        this.errorUrl = errorUrl;
    }

    protected String getErrorUrl() {
        return errorUrl;
    }

    protected String getErrorUrl(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        return "".equals(contextPath) ? getErrorUrl() : contextPath + getErrorUrl();
    }

    protected boolean isLogin() {
        return SecurityLoginUtil.isLogin();
    }

    protected String getMessage(String code, String[] args, HttpServletRequest request) {
        Locale locale = localeResolver.resolveLocale(request);

        return messageSource.getMessage(code, args, code, locale);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ade)
            throws IOException, ServletException {

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);

        String errorCode = CmErrorCode.ACCESS_DENIED.getErrorId();

        if (!isLogin()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            errorCode = CmErrorCode.NOT_LOGIN.getErrorId();
        } else if (ade instanceof MissingCsrfTokenException) {
            errorCode = CmErrorCode.CSRF_TOKEN_MISSING.getErrorId();
        } else if (ade instanceof InvalidCsrfTokenException) {
            errorCode = CmErrorCode.CSRF_TOKEN_IS_INVALID.getErrorId();
        }

        logger.error("errorCode: " + errorCode, ade);

        String errorMsg = getMessage(errorCode, null, request);

        if (!writeApiError(request, response, errorCode, errorMsg)) {
            response.sendRedirect(getErrorUrl(request));
        }
    }
}
