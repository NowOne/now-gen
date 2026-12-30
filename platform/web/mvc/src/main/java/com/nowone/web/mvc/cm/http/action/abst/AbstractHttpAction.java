package com.nowone.web.mvc.cm.http.action.abst;

import com.nowone.cm.service.ErrorMsgService;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.abst.AbstractHttpService;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.core.convert.ConversionService;
import org.springframework.ui.Model;
import org.springframework.validation.Validator;

public class AbstractHttpAction extends AbstractHttpService {

    public AbstractHttpAction(
            HttpModelService httpModelService,
            CmMessages cmMessageService,
            ErrorMsgService errorMsgService,
            ConversionService conversionService,
            Validator validator) {
        super(httpModelService, cmMessageService, errorMsgService, conversionService, validator);
    }

    /**
     * 기본 속성을 설정한다.
     * @param model
     * @param request
     */
    protected void setPublicModel(Model model, HttpServletRequest request) {

        String contextPath = request.getContextPath();
        String baseUrl = httpModelService.getBaseUrl(request);
        model.addAttribute("baseUrl", baseUrl);
        // model.addAttribute("basePath", basePath);

        String pubKeyStr = httpModelService.getKeyPairService().publicToBase64();
        model.addAttribute("publicKey", pubKeyStr);

        model.addAttribute("contextPath", contextPath);
        // model.addAttribute("spubk", getPublicKey());

        Map<String, Object> versionMap = httpModelService.getVersionInfo();

        model.addAllAttributes(versionMap);

        // model.addAttribute("appVersion", appVersion);

        /*
        String tabId = (String)request.getSession().getAttribute(ParamConst.PARAM_TAB_ID);
        if( tabId != null ) {
        	model.addAttribute("tabId", tabId);
        }
        */

    }
}
