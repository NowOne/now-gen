package com.nowone.web.mvc.cm.http.action.abst;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.web.cm.http.action.HttpParam;
import com.nowone.web.cm.http.action.RestAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.convert.ConversionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Validator;

@Slf4j
public abstract class AbstractRestHttpAction extends AbstractHttpAction implements RestAction {

    public AbstractRestHttpAction(
            HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            Validator validator) {
        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator);
    }

    protected String getProperty(String name) {
        return httpModelService.getProperty(name, null);
    }

    protected CmUserInfo getLoginInfo(HttpServletRequest request) {
        return httpModelService.getLoginInfo(request);
    }

    /**
     * ajax 호출시 에러 처리
     *
     * @param request
     * @param response
     * @param e
     * @return
     */
    protected ResponseEntity<?> errorApi(HttpServletRequest request, HttpServletResponse response, Exception e) {

        if (e instanceof CmException) {
            throw (CmException) e;
        }

        throw new CmException(e);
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

    protected boolean isPost(HttpServletRequest request) {
        return "POST".equalsIgnoreCase(request.getMethod());
    }

    /**
     * 로그인 여부
     * @param request
     * @param response
     * @return
     */
    protected boolean isLogin(HttpServletRequest request, HttpServletResponse response) {
        return httpModelService.isLogin(request);
    }

    /**
     * API 방식으로 호출 했을 경우 로그인 되지 않았을 경우처리
     *
     * @param request
     * @param response
     * @return
     */
    protected ResponseEntity<?> apiNotLogin(HttpServletRequest request, HttpServletResponse response) {
        CmException e = new CmException(CmErrorCode.NOT_LOGIN, "not login");

        return errorApi(request, response, e);
    }

    /**
     * url 접근 근한 여부
     * @param request
     * @return
     */
    protected boolean checkUrlAccessible(HttpServletRequest request) {
        return true;
    }

    /**
     * Ajax 방식으로 호출 했을 경우 권한이 없을 경우처리
     *
     * @param request
     * @param response
     * @return
     */
    protected ResponseEntity<?> processForbiddenApi(HttpServletRequest request, HttpServletResponse response) {

        CmException e = new CmException(CmErrorCode.ACCESS_DENIED, "ACCESS_DENIED");

        log.error("checkUrlAccessible false", e);

        String errorId = e.getErrorId();

        String msg = httpModelService.getCmMessages().i18n(e, request);

        CmmDTO.Response<String> dto = new CmmDTO.Response<String>(false, errorId, msg);

        return new ResponseEntity<>(dto, HttpStatus.FORBIDDEN);
    }

    /**
     * ajax 보냈을 경우 처리
     * @param model
     * @param request
     * @param response
     * @return
     * @throws Exception
     */
    public ResponseEntity<?> processApi(HttpParam param) throws Exception {
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @Override
    public ResponseEntity<?> perform(HttpParam param) {
        HttpServletRequest request = param.getRequest();
        HttpServletResponse response = param.getResponse();

        if (!isLogin(request, response)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            // 로그인 되지 않았을 경우
            return apiNotLogin(request, response);
        }

        if (!checkUrlAccessible(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);

            return processForbiddenApi(request, response);
        }

        try {
            return processApi(param);
        } catch (Exception e) {

            return errorApi(request, response, e);
        }
    }
}
