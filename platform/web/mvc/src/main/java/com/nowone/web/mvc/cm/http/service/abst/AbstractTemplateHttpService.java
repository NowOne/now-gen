package com.nowone.web.mvc.cm.http.service.abst;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.cm.util.StringCheck;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.TemplateHttpService;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.ConversionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.validation.Validator;

@Slf4j
public abstract class AbstractTemplateHttpService extends AbstractHttpService implements TemplateHttpService {

    protected String prefixTpl = "ttpl.admin.";

    protected final String basePath;

    public AbstractTemplateHttpService(
            HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            Validator validator,
            String basePath,
            @Value("${prefix.tpl:ttpl.admin.}") String prefixTpl) {
        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator);

        this.basePath = basePath;
        this.prefixTpl = prefixTpl;
    }

    /**
     * template를 가져온다.
     * @param pageId
     * @return
     */
    protected String getTemplate(String pageId) {
        if (StringCheck.isEmpty(pageId)) {
            pageId = "ttpl.admin.index";
        }

        String tpl = getProperty(pageId);

        if (StringCheck.isEmpty(tpl)) {
            // 관리자 뷰 ID는 A2UI 등록부에서만 사용한다. 일반 템플릿의 빈 응답은 별도 조각으로 유지한다.
            return "fragments/blank";
        }

        return tpl;
    }

    /**
     * template fragment를 가져온다.
     * @param pageId
     * @return
     */
    protected String getFragmentTemplate(String pageId) {
        return getTemplate(pageId) + " :: frag-content";
    }

    /**
     *  page id를 가져온다.
     * @param request
     * @return
     */
    protected String getPageId(HttpServletRequest request) {
        String path = httpModelService.getPath(basePath, request);

        if (StringCheck.isEmpty(path)) {
            path = "index";
        }

        return prefixTpl + path;
    }

    /** 독립 실행 화면에 명시된 스크립트만 모델에 전달한다. */
    protected String getPageJs(String pageId) {
        return getProperty(pageId + ".js");
    }

    /**
     * 기본 속성을 설정한다.
     * @param model
     * @param request
     */
    protected void setPublicModel(Model model, HttpServletRequest request) {

        Map<String, Object> requestInfoMap = httpModelService.getRequestInfo(request);
        model.addAllAttributes(requestInfoMap);

        Map<String, Object> versionInfoMap = httpModelService.getVersionInfo();
        model.addAllAttributes(versionInfoMap);

        Map<String, Object> propInfoMap = httpModelService.getPropInfo();
        model.addAllAttributes(propInfoMap);

        CmUserInfo userInfo = getLoginInfo(request);

        if (userInfo != null) {
            model.addAttribute("userInfo", userInfo);

            String navMenu = httpModelService.getMenu(request);
            if (navMenu != null) {
                model.addAttribute("navMenu", navMenu);
            }
        }
    }

    protected void setPageModel(Model model, String pageId, HttpServletRequest request) {

        /*  예제
        Map<String, Object> jsPageData = new HashMap<>();
        jsPageData.put("abc", "abcde");
        jsPageData.put("age", 5);

        model.addAttribute("jsJsonData", JsonUtil.objectToString(jsPageData));
        */

    }

    /**
     * 모든  페이지에 필요한 Config 설정
     * @param model
     * @param pageId
     * @param request
     */
    protected void setPublicConfig(Model model, HttpServletRequest request) {}

    /**
     * 각 페이지에 필요한 Config 설정
     * @param model
     * @param pageId
     * @param request
     */
    protected void setPageConfig(Model model, String pageId, HttpServletRequest request) {
        /*
        if("ttpl.admin.user".equals(pageId) || "ttpl.admin.admin".equals(pageId)) {
        	int idMinlength = configCacheService.getInt("userid.min.length", 5);
        	model.addAttribute("idMinlength", idMinlength);

        	int idMaxlength = configCacheService.getInt("userid.max.length", 30);
        	model.addAttribute("idMaxlength", idMaxlength);

        	int idFirstEnglish = configCacheService.getInt("userid.first.english.count", 1);
        	model.addAttribute("idFirstEnglish", idFirstEnglish);

        	String idPattern = configCacheService.get("userid.check.pattern", "^[a-zA-Z0-9]*$");
        	model.addAttribute("idPattern", idPattern);
        }
        */
    }

    /**
     * postHtml 에러 처리
     * @param model
     * @param request
     * @param response
     * @param e
     * @return
     */
    protected String errorHtml(Model model, HttpServletRequest request, HttpServletResponse response, Exception e) {
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

        Map<String, Object> versionInfoMap = httpModelService.getVersionInfo();
        model.addAllAttributes(versionInfoMap);

        model.addAttribute("errorMsg", e.getMessage());

        boolean isPost = this.isPost(request);

        if (isPost) {
            return "error/templateError" + " :: frag-content";
        } else {
            return "error/templateError";
        }
    }

    /**
     * ajax 호출시 에러 처리
     * @param model
     * @param request
     * @param response
     * @param e
     * @return
     */
    protected ResponseEntity<?> errorApi(
            Model model, HttpServletRequest request, HttpServletResponse response, Exception e) {

        if (e instanceof CmException) {
            throw (CmException) e;
        }

        throw new CmException(e);
    }

    /**
     * POST 방식으로 호출 했을 경우 로그인 되지 않았을 경우처리
     * @param model
     * @param request
     * @param response
     * @return
     */
    protected String postNotLogin(Model model, HttpServletRequest request, HttpServletResponse response) {
        return getFragmentTemplate("ttpl.admin.blank");
    }

    /**
     * API 방식으로 호출 했을 경우 로그인 되지 않았을 경우처리
     * @param model
     * @param request
     * @param response
     * @return
     */
    protected ResponseEntity<?> apiNotLogin(Model model, HttpServletRequest request, HttpServletResponse response) {
        CmException e = new CmException(CmErrorCode.NOT_LOGIN, "not login");

        return errorApi(model, request, response, e);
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
     * GET, Post 방식으로 호출 했을 경우 권한이 없을 경우처리
     * @param model
     * @param request
     * @param response
     * @return
     */
    protected String processForbiddenHtml(Model model, HttpServletRequest request, HttpServletResponse response) {

        boolean isPost = this.isPost(request);

        CmException e = new CmException(CmErrorCode.ACCESS_DENIED);
        log.error("checkUrlAccessible false", e);

        if (isPost) {
            return getFragmentTemplate("ttpl.admin.blank");
        }

        throw e;
    }

    /**
     * Ajax 방식으로 호출 했을 경우 권한이 없을 경우처리
     * @param model
     * @param request
     * @param response
     * @return
     */
    protected ResponseEntity<?> processForbiddenApi(
            Model model, HttpServletRequest request, HttpServletResponse response) {

        CmException e = new CmException(CmErrorCode.ACCESS_DENIED, "ACCESS_DENIED");

        log.error("checkUrlAccessible false", e);

        String errorId = e.getErrorId();

        String msg = httpModelService.getCmMessages().i18n(e, request);

        CmmDTO.Response<String> dto = new CmmDTO.Response<String>(false, errorId, msg);

        return new ResponseEntity<>(dto, HttpStatus.FORBIDDEN);
    }

    /**
     * Get 방식 로직 처리
     * @param model
     * @param request
     * @param response
     * @return
     */
    protected String processGet(Model model, HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        String pageId = getPageId(request);

        String pageJs = getPageJs(pageId);
        if (!StringCheck.isEmpty(pageJs)) {
            model.addAttribute("pageJs", pageJs);
        }

        String template = getTemplate(pageId);

        setPublicModel(model, request);
        setPageModel(model, pageId, request);

        setPublicConfig(model, request);
        setPageConfig(model, pageId, request);

        model.addAttribute("basePath", basePath);

        return template;
    }

    /**
     * Post 방식 로직 처리
     * @param model
     * @param request
     * @param response
     * @return
     */
    protected String processPost(Model model, HttpServletRequest request, HttpServletResponse response)
            throws Exception {

        String pageId = getPageId(request);

        String pageJs = getPageJs(pageId);
        if (!StringCheck.isEmpty(pageJs)) {
            model.addAttribute("pageJs", pageJs);
        }

        String template = getFragmentTemplate(pageId);
        /*
        if(true) {
        	throw new RuntimeException("test");
        }
        */
        setPageModel(model, pageId, request);
        setPageConfig(model, pageId, request);

        return template;
    }

    /**
     * ajax 보냈을 경우 처리
     * @param model
     * @param request
     * @param response
     * @return
     * @throws Exception
     */
    public ResponseEntity<?> processApi(Model model, HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * get으로 요청시는 전체 페이지를 보낸다.
     */
    @Override
    public String getHtml(Model model, HttpServletRequest request, HttpServletResponse response) {

        if (!isLogin(request)) {
            // 로그인 되지 않았을 경우
            return getNotLogin(model, request, response);
        }

        if (!checkUrlAccessible(request)) {
            return processForbiddenHtml(model, request, response);
        }

        model.addAttribute("httpMethod", "GET");

        try {
            // Get 로직 처리
            return processGet(model, request, response);

        } catch (Exception e) {

            log.error("Template getHtml Error", e);

            return errorHtml(model, request, response, e);
        }
    }

    /**
     * post 요청시는 fragment 부분만 보낸다.
     */
    @Override
    public String postHtml(Model model, HttpServletRequest request, HttpServletResponse response) {

        if (!isLogin(request)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            // 로그인 되지 않았을 경우
            return postNotLogin(model, request, response);
        }

        if (!checkUrlAccessible(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);

            return processForbiddenHtml(model, request, response);
        }

        model.addAttribute("httpMethod", "POST");

        try {
            // post 방식 로직 처리
            return processPost(model, request, response);

        } catch (Exception e) {

            log.error("Template postHtml Error", e);

            return errorHtml(model, request, response, e);
        }
    }

    @Override
    public ResponseEntity<?> requestApi(Model model, HttpServletRequest request, HttpServletResponse response) {

        if (!isLogin(request)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            // 로그인 되지 않았을 경우
            return apiNotLogin(model, request, response);
        }

        if (!checkUrlAccessible(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);

            return processForbiddenApi(model, request, response);
        }

        try {
            return processApi(model, request, response);
        } catch (Exception e) {

            log.error("Template requestApi Error", e);

            return errorApi(model, request, response, e);
        }
    }
}
