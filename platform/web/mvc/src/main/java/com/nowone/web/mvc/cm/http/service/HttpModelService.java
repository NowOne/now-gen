package com.nowone.web.mvc.cm.http.service;

import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.web.cm.service.WebScriptCrypto;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * Page에 사용할 기본 모델
 * Resource(name="${bean.http.model.service:defaultHttpModelService}")
 */
public interface HttpModelService {

    String getProperty(String name, String defaultValue);

    /**
     * basePath 이후의 path를 가져온다.
     * @param request
     * @return
     */
    String getPath(String basePath, HttpServletRequest request);

    String getBaseUrl(HttpServletRequest request);

    /**
     * 암호화 Server public key
     * @param request
     * @return
     */
    String getServerPublicKeyBase64(HttpServletRequest request);

    /**
     * 메뉴 정보를 가져온다.
     * @param request
     * @return
     */
    String getMenu(HttpServletRequest request);

    /**
     * 로그인 여부
     * @param request
     * @return
     */
    boolean isLogin(HttpServletRequest request);

    /**
     * 로그인한 사용자 정보
     * @return
     */
    CmUserInfo getLoginInfo(HttpServletRequest request);

    /**
     * 로그인 url
     * @return
     */
    String getLoginUrl();

    /**
     * 로그인 url
     * @return
     */
    String getLogoutUrl();

    /**
     * 비밀번호 변경 url
     * @return
     */
    String getChangePasswordUrl();

    /**
     * javascript version 정보
     * @return
     */
    Map<String, String> getExtJsVersion();

    /**
     * 버전 정보를 가져온다.
     * @return
     */
    Map<String, Object> getVersionInfo();

    /**
     * request의 필요정보및 url 정보를 가져온다.
     * @param request
     * @return
     */
    Map<String, Object> getRequestInfo(HttpServletRequest request);

    /**
     * 설정 정보
     * @return
     */
    Map<String, Object> getPropInfo();

    /**
     * 비밀키 공개키  서비스
     * @return
     */
    KeyPairService getKeyPairService();

    /**
     * 웹 암호화 서비스
     * @return
     */
    WebScriptCrypto getWebScriptCrypto();

    /**
     * 다국어 서비스
     * @return
     */
    CmMessages getCmMessages();
}
