package com.nowone.web.mvc.spring.exception;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Controller에서 에러 발생시 처리
 *
 * @author nowone12
 *
 */
public abstract class AbstractExceptionHandler {
    private static final String LAST_RESORT_ERROR_MESSAGE = "Unable to process the request.";
    private static final List<CmErrorCode> PUBLIC_ERROR_CODES =
            List.of(CmErrorCode.ACCESS_DENIED, CmErrorCode.DATA_NOT_FOUND, CmErrorCode.SERVER_ERROR);

    private final Logger logger = LoggerFactory.getLogger(getClass());

    protected final CmMessages messageService;

    public AbstractExceptionHandler(CmMessages messageService) {
        this.messageService = messageService;
    }

    public String i18n(CmException e, HttpServletRequest request) {
        return messageService.i18n(e, request);
    }

    public String i18n(Exception e, HttpServletRequest request) {
        CmException ce = e instanceof CmException cm ? cm : new CmException(CmErrorCode.HTTP_CONNECT, e);

        return i18n(ce, request);
    }

    public String i18n(String msgCode, String[] args, HttpServletRequest request) {
        Locale locale = messageService.getLocale(request);
        return i18n(msgCode, args, locale);
    }

    public String i18n(String msgCode, String[] args, Locale locale) {
        return messageService.i18n(msgCode, args, locale);
    }

    /** 예외에 담긴 임의 식별자 대신 공개가 허용된 공통 코드만 선택한다. */
    final CmErrorCode publicErrorCode(Exception exception) {
        if (exception instanceof CmException cmException) {
            for (CmErrorCode code : PUBLIC_ERROR_CODES) {
                if (code.getErrorId().equals(cmException.getErrorId())) {
                    return code;
                }
            }
        }
        return CmErrorCode.SERVER_ERROR;
    }

    /** 공개 번들 문구가 없으면 같은 로케일에서 공통 대체 문구를 찾는다. */
    final String publicErrorMessage(CmErrorCode code, HttpServletRequest request) {
        Locale locale;
        try {
            locale = messageService.getLocale(request);
        } catch (RuntimeException ignored) {
            // 로케일 해석에 실패해도 기본 번들 조회는 시도한다.
            locale = Locale.ROOT;
        }
        if (locale == null) {
            locale = Locale.ROOT;
        }

        String message = resolvePublicMessage(code, locale);
        if (message != null) {
            return message;
        }
        String fallback = resolvePublicMessage(CmErrorCode.PUBLIC_ERROR_FALLBACK, locale);
        return fallback != null ? fallback : LAST_RESORT_ERROR_MESSAGE;
    }

    /** 예외 인자나 확인되지 않은 메시지 키를 공개 문구로 표시하지 않는다. */
    private String resolvePublicMessage(CmErrorCode code, Locale locale) {
        String messageId = code.getMsgId();
        try {
            String message = messageService.i18n(messageId, null, locale);
            if (message != null && !message.isBlank() && !messageId.equals(message)) {
                return message;
            }
        } catch (RuntimeException ignored) {
            // 번역 조회 오류는 공개하지 않고 다음 후보 문구를 사용한다.
        }
        return null;
    }

    /**
     * 로그 기록
     * @param exception
     */
    protected String getLogMsg(CmException e) {
        return getLogMsg(e, null);
    }

    /**
     * 로그 기록
     * @param exception
     */
    protected String getLogMsg(Exception e) {
        return getLogMsg(e, null);
    }

    /**
     * 일반 로그에 기록할 진단 메타데이터를 만든다.
     * @param e 오류를 코드로 분류할 때만 사용하는 예외
     * @param msg 호환성을 위해 유지한 인자이며 로그에 포함하지 않는다.
     */
    protected String getLogMsg(Exception e, String msg) {
        return "mvc_error correlationId=" + UUID.randomUUID() + " errorId="
                + publicErrorCode(e).getErrorId();
    }

    /**
     * 로그 기록
     * @param exception
     */
    protected void log(CmException e) {
        log(e, null);
    }

    /**
     * 로그 기록
     * @param exception
     */
    protected void log(CmException e, String msg) {
        log((Exception) e, msg);
    }

    /**
     * 로그 기록
     * @param exception
     */
    protected void log(Exception e) {
        log(e, null);
    }

    /**
     * 로그 기록
     * @param exception
     */
    protected void log(Exception e, String msg) {
        logger.error(getLogMsg(e, msg));
    }
}
