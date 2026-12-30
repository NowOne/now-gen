package com.nowone.web.mvc.spring.security;

import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.service.LogDataService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.session.SessionInformationExpiredEvent;
import org.springframework.security.web.session.SessionInformationExpiredStrategy;
import org.springframework.security.web.util.UrlUtils;
import org.springframework.util.Assert;
import org.springframework.web.servlet.LocaleResolver;

public class SecuritySessionInformationExpiredStrategy extends AbstractSecurityErrorResponse
        implements SessionInformationExpiredStrategy {
    private final Logger logger = LoggerFactory.getLogger(getClass());

    protected final String destinationUrl;
    protected final RedirectStrategy redirectStrategy;

    protected final MessageSource messageSource;

    protected final LocaleResolver localeResolver;

    protected final LogDataService logDataService;

    public SecuritySessionInformationExpiredStrategy(
            MessageSource messageSource, LocaleResolver localeResolver, String invalidSessionUrl) {
        this(messageSource, localeResolver, invalidSessionUrl, null);
    }

    public SecuritySessionInformationExpiredStrategy(
            MessageSource messageSource, LocaleResolver localeResolver, String invalidSessionUrl, String graphqlUrl) {
        this(messageSource, localeResolver, null, invalidSessionUrl, graphqlUrl);
    }

    public SecuritySessionInformationExpiredStrategy(
            MessageSource messageSource,
            LocaleResolver localeResolver,
            RedirectStrategy redirectStrategy,
            String invalidSessionUrl,
            String graphqlUrl) {
        this(messageSource, localeResolver, redirectStrategy, null, invalidSessionUrl, graphqlUrl);
    }

    public SecuritySessionInformationExpiredStrategy(
            MessageSource messageSource,
            LocaleResolver localeResolver,
            RedirectStrategy redirectStrategy,
            LogDataService logDataService,
            String invalidSessionUrl,
            String graphqlUrl) {
        super(graphqlUrl);
        Assert.isTrue(UrlUtils.isValidRedirectUrl(invalidSessionUrl), "url must start with '/' or with 'http(s)'");
        this.destinationUrl = invalidSessionUrl;

        this.redirectStrategy = redirectStrategy != null ? redirectStrategy : new DefaultRedirectStrategy();
        this.messageSource = messageSource;
        this.localeResolver = localeResolver;
        this.logDataService = logDataService;
    }

    protected String getMessage(String code, String[] args, HttpServletRequest request) {
        Locale locale = localeResolver.resolveLocale(request);

        return messageSource.getMessage(code, args, locale);
    }

    @Override
    public void onExpiredSessionDetected(SessionInformationExpiredEvent event) throws IOException {
        handleExpiredSessionDetected(event);

        HttpServletRequest request = event.getRequest();
        HttpServletResponse response = event.getResponse();

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        String errorId = CmErrorCode.LOGOUT_BY_FORCED_EXPIRED.getErrorId();

        if (!writeApiError(request, response, errorId, errorId)) {
            logger.debug("Redirecting to '{}'", destinationUrl);
            redirectStrategy.sendRedirect(request, response, destinationUrl);
        }
    }

    protected void handleExpiredSessionDetected(SessionInformationExpiredEvent event) {
        SessionInformation info = event.getSessionInformation();

        Object principal = info.getPrincipal();

        if (principal == null) {
            return;
        }

        try {

            String userId = null;
            String userOid = null;
            if (principal instanceof String) {
                userId = (String) principal;
                logger.info(" session expired:{} ", userId);
            } else if (principal instanceof SecurityUserDetails
                    && ((SecurityUserDetails) principal).getUserInfo() != null) {
                userId = ((SecurityUserDetails) principal).getUserInfo().getUserId();
                userOid = ((SecurityUserDetails) principal).getUserInfo().getOid();

                logger.info(" session expired:{}({}) ", userId, userOid);
            }

            if (logDataService == null) {
                logger.error("SecuritySessionInformationExpiredStrategy : logDataService == null");
                return;
            }

            CmmDTO.Holder holder = CmmDTO.Holder.builder()
                    .data("auditLogEvent", "ADMIN_SESSION_EXPIRED")
                    .data("success", true)
                    .data("desc", "security session expired")
                    .data("userId", userId)
                    .data("userOid", userOid)
                    .build();

            logDataService.addLog(LogDataService.LOGIN_HISTORY, holder);

        } catch (Exception e) {
            logger.error(" session expired error", e);
        }
    }
}
