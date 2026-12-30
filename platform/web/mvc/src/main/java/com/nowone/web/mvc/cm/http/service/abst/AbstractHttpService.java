package com.nowone.web.mvc.cm.http.service.abst;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.service.CmMessages;
import com.nowone.web.mvc.cm.util.HttpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.convert.ConversionService;
import org.springframework.ui.Model;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Validator;
import org.springframework.web.bind.ServletRequestDataBinder;

public class AbstractHttpService {

    protected final CmMessages cmMessageService;

    protected final ErrorMsgService errorMsgService;

    protected final ConversionService conversionService;

    protected final Validator validator;

    protected final HttpModelService httpModelService;

    public AbstractHttpService(
            HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            Validator validator) {
        this.httpModelService = httpModelService;
        this.cmMessageService = cmMessageService;
        this.errorMsgService = errorMsgService;
        this.conversionService = conversionService;
        this.validator = validator;
    }

    /**
     * contextPath를 제거한 url을 돌려준다.
     * @param request
     * @return
     */
    protected String getRequestPath(HttpServletRequest request) {
        return HttpUtil.getRequestPath(request);
    }

    protected boolean isPost(HttpServletRequest request) {
        return "POST".equalsIgnoreCase(request.getMethod());
    }

    /**
     * 로그인 여부
     * @param request
     * @return
     */
    protected boolean isLogin(HttpServletRequest request) {
        return httpModelService.isLogin(request);
    }

    /**
     * 로그인 사용자 정보
     * @param request
     * @return
     */
    protected CmUserInfo getLoginInfo(HttpServletRequest request) {
        return httpModelService.getLoginInfo(request);
    }

    /**
     * 로그인 URL
     * @param request
     * @return
     */
    protected String getLoginUrl(HttpServletRequest request) {
        return httpModelService.getLoginUrl();
    }

    /**
     * GET 방식으로 호출 했을 경우 로그인 되지 않았을 경우처리
     * @param model
     * @param request
     * @param response
     * @return
     */
    protected String getNotLogin(Model model, HttpServletRequest request, HttpServletResponse response) {

        // 로그인 페이지로 redirect
        return "redirect:" + getLoginUrl(request);
    }

    /**
     * contextPath를 제거한 url을 돌려준다.
     * @param request
     * @return
     */
    protected String getUrl(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String uri = request.getRequestURI();
        return uri.startsWith(contextPath) ? uri.substring(contextPath.length()) : uri;
    }

    /**
     * HTTP 요청을 DTO로 변환하고 기본 Validation을 수행한다.
     *
     * @param request HTTP 요청
     * @param clazz DTO 클래스
     * @return 바인딩된 DTO
     * @throws BindException 바인딩 또는 검증 오류
     */
    protected <T> T bindToDTO(HttpServletRequest request, Class<T> clazz) throws BindException {
        return bindToDTO(request, clazz, new Object[0]);
    }

    /**
     * HTTP 요청을 DTO로 변환하고 Validation Groups를 적용한다.
     *
     * @param request HTTP 요청
     * @param clazz DTO 클래스
     * @param validationHints Validation Group 또는 Hint
     * @return 바인딩 및 검증된 DTO
     * @throws BindException 바인딩 또는 검증 오류
     */
    protected <T> T bindToDTO(HttpServletRequest request, Class<T> clazz, Object... validationHints)
            throws BindException {
        try {
            T target = clazz.getDeclaredConstructor().newInstance();
            ServletRequestDataBinder binder = new ServletRequestDataBinder(target, clazz.getSimpleName());

            // Spring MVC 타입 변환 설정
            if (conversionService != null) {
                binder.setConversionService(conversionService);
            }

            // 중첩 객체 자동 생성 제한
            binder.setAutoGrowNestedPaths(false);
            // HTTP 요청 파라미터 바인딩
            binder.bind(request);

            // Bean Validation
            if (validator != null) {
                binder.addValidators(validator);
                binder.validate(validationHints);
            }

            // 바인딩 및 검증 오류 확인

            BindingResult result = binder.getBindingResult();

            if (result.hasErrors()) {
                throw new BindException(result);
            }

            return target;
        } catch (BindException e) {
            throw e;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("DTO creation failed: " + clazz.getSimpleName(), e);
        }
    }

    protected String getProperty(String name) {
        return httpModelService.getProperty(name, null);
    }
}
