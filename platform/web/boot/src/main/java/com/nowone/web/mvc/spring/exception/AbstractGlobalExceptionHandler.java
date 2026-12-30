package com.nowone.web.mvc.spring.exception;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

/**
 * Controller에서 에러 발생시 처리
 *
 * @author nowone12
 *
 */
public abstract class AbstractGlobalExceptionHandler extends AbstractExceptionHandler {

    protected final String mainJsVersion;

    protected final String mainFileVersion;

    protected final String extJsVersion;

    protected Map<String, String> extJsVersionMap;

    private final String errorDefaultHtml;

    public AbstractGlobalExceptionHandler(
            CmMessages messageService,
            String mainJsVersion,
            String mainFileVersion,
            String extJsVersion,
            String errorDefaultHtml) {
        super(messageService);

        this.mainJsVersion = mainJsVersion;
        this.mainFileVersion = mainFileVersion;
        this.extJsVersion = extJsVersion;
        this.errorDefaultHtml = errorDefaultHtml;
    }

    protected String getErrorHtml() {
        return errorDefaultHtml;
    }

    /**
     * javascript version 정보
     * @return
     */
    protected Map<String, String> getExtJsVersion() {
        if (StringCheck.isEmpty(extJsVersion)) {
            extJsVersionMap = new HashMap<>();
        } else {
            extJsVersionMap = JsonUtil.toStringMap(extJsVersion);
        }

        return extJsVersionMap;
    }

    /**
     * 기본 속성을 설정한다.
     * @param model
     * @param request
     */
    protected ModelAndView getModelAndView(HttpServletRequest request) {
        ModelAndView modelAndView = new ModelAndView(getErrorHtml());

        String contextPath = request.getContextPath();

        modelAndView.addObject("contextPath", contextPath);
        modelAndView.addObject("extJsVersion", getExtJsVersion());
        modelAndView.addObject("mainJsVersion", mainJsVersion);
        modelAndView.addObject("mainFileVersion", mainFileVersion);

        return modelAndView;
    }

    @ExceptionHandler(value = CmException.class)
    public ModelAndView cmException(HttpServletRequest request, HttpServletResponse response, CmException exception) {
        CmErrorCode code = publicErrorCode(exception);
        String errorMsg = publicErrorMessage(code, request);
        log(exception); // 로그 남기기

        String errorId = code.getErrorId();

        ModelAndView modelAndView = getModelAndView(request);
        modelAndView.addObject(CmParam.ERROR, errorId);
        modelAndView.addObject(CmParam.ERROR_MSG, errorMsg);
        applyErrorStatus(response, exception);
        return modelAndView;
    }

    @ExceptionHandler(value = Exception.class)
    public ModelAndView exception(HttpServletRequest request, HttpServletResponse response, Exception exception) {
        String errorMsg = publicErrorMessage(CmErrorCode.SERVER_ERROR, request);
        log(exception); // 로그 남기기

        String errorId = CmErrorCode.SERVER_ERROR.getErrorId();

        ModelAndView modelAndView = getModelAndView(request);
        modelAndView.addObject(CmParam.ERROR, errorId);
        modelAndView.addObject(CmParam.ERROR_MSG, errorMsg);
        applyErrorStatus(response, exception);
        return modelAndView;
    }

    /** 오류 뷰를 반환하기 전에 아직 전송되지 않은 응답에만 오류 상태를 적용한다. */
    private void applyErrorStatus(HttpServletResponse response, Exception exception) {
        if (response.isCommitted()) {
            return;
        }

        int status = switch (exception) {
            case ErrorResponse errorResponse -> errorResponse.getStatusCode().value();
            case CmException cmException -> cmException.getStatusCode();
            default -> HttpStatus.INTERNAL_SERVER_ERROR.value();
        };
        response.setStatus(status >= 400 && status <= 599 ? status : HttpStatus.INTERNAL_SERVER_ERROR.value());
    }
}
