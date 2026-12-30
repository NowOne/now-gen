package com.nowone.web.mvc.cm.http.service.abst;

import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.tree.MenuNodeService;
import com.nowone.cm.tree.PathNode;
import com.nowone.cm.tree.PathNodeService;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.web.cm.service.WebScriptCrypto;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.env.Environment;

/**
 * httpservice 에서 사용하는 공통 정보를 모아 놓은 서비스
 */
public abstract class AbstractHttpModelService implements HttpModelService {

    // @Autowired
    protected final Environment env;

    protected final CmMessages messageService;

    protected final WebScriptCrypto webScriptCrypto;

    protected final KeyPairService keyPairService;

    protected final MenuNodeService menuNodeService;

    protected final PathNodeService pathNodeService;

    // @Value("${site.base.path:/adm}")
    // protected final String basePath;

    protected final String loginUrl;

    protected final String logoutUrl;

    protected final String changePasswordUrl;

    protected final boolean encGql;

    protected final String mainJsVersion;

    protected final String mainFileVersion;

    protected final Map<String, String> extJsVersionMap;

    protected final Map<String, Object> versionInfoMap;

    protected final Map<String, Object> propInfoMap;

    public AbstractHttpModelService(
            Environment env,
            CmMessages messageService,
            WebScriptCrypto webScriptCrypto,
            KeyPairService keyPairService,
            MenuNodeService menuNodeService,
            PathNodeService pathNodeService,
            String loginUrl,
            String logoutUrl,
            String changePasswordUrl,
            boolean encGql,
            String mainJsVersion,
            String mainFileVersion,
            String extJsVersion) {
        this.env = env;
        this.messageService = messageService;
        this.webScriptCrypto = webScriptCrypto;
        this.keyPairService = keyPairService;

        this.menuNodeService = menuNodeService;
        this.pathNodeService = pathNodeService;

        this.loginUrl = loginUrl;
        this.logoutUrl = logoutUrl;
        this.changePasswordUrl = changePasswordUrl;
        this.encGql = encGql;
        this.mainJsVersion = mainJsVersion;
        this.mainFileVersion = mainFileVersion;
        this.extJsVersionMap = initExtJsVersion(extJsVersion);
        this.propInfoMap = initPropInfo();

        this.versionInfoMap = Map.of(
                "extJsVersion", extJsVersionMap,
                "mainJsVersion", mainJsVersion,
                "mainFileVersion", mainFileVersion);
    }

    @Override
    public String getProperty(String name, String defaultValue) {
        return env.getProperty(name, defaultValue);
    }

    @Override
    public String getLoginUrl() {
        return loginUrl;
    }

    @Override
    public String getLogoutUrl() {
        return logoutUrl;
    }

    @Override
    public String getChangePasswordUrl() {
        return changePasswordUrl;
    }

    /**
     * basePath 이후의 path를 가져온다.
     * @param request
     * @return
     */
    @Override
    public String getPath(String basePath, HttpServletRequest request) {
        String uri = request.getRequestURI().trim();
        String checkBasePath = basePath + "/";
        int index = uri.indexOf(basePath + "/");
        if (index == -1 || uri.equals(checkBasePath)) {
            return "";
        }

        index += basePath.length() + 1;
        return uri.substring(index);
    }

    /**
     * 메뉴 정보를 가져온다.
     * @param request
     * @return
     */
    @Override
    public String getMenu(HttpServletRequest request) {

        CmUserInfo userInfo = this.getLoginInfo(request);

        if (userInfo == null) {
            return null;
        }

        Map<String, Object> params = new HashMap<>();
        params.put("compOid", userInfo.getCompOid());
        params.put("userOid", userInfo.getOid());

        List<? extends PathNode> treeList = menuNodeService.getList(params);

        return pathNodeService.render(treeList, null, menuNodeService.isFlat());
    }

    @Override
    public String getBaseUrl(HttpServletRequest request) {

        String scheme = request.getScheme(); // http
        String serverName = request.getServerName(); // hostname.com
        int serverPort = request.getServerPort(); // 80
        String serverPostStr = serverPort == 80 ? "" : ":" + serverPort;
        String contextPath = request.getContextPath(); // /mywebapp

        return scheme + "://" + serverName + serverPostStr + contextPath;
    }

    protected Map<String, String> initExtJsVersion(String extJsVersion) {

        if (StringCheck.isEmpty(extJsVersion)) {
            return Map.of();
        }

        Map<String, String> map = JsonUtil.toStringMap(extJsVersion);

        return Collections.unmodifiableMap(map);
    }

    protected Map<String, Object> initPropInfo() {

        return Map.of("checkGQLEnc", encGql);
    }

    /**
     * javascript version 정보
     * @return
     */
    @Override
    public Map<String, String> getExtJsVersion() {
        return this.extJsVersionMap;
    }

    @Override
    public Map<String, Object> getVersionInfo() {
        return this.versionInfoMap;
    }

    @Override
    public Map<String, Object> getPropInfo() {
        return this.propInfoMap;
    }

    @Override
    public Map<String, Object> getRequestInfo(HttpServletRequest request) {

        Map<String, Object> map = new HashMap<>();

        String contextPath = request.getContextPath();
        String baseUrl = getBaseUrl(request);

        map.put("baseUrl", baseUrl);
        map.put("logoutUrl", logoutUrl);
        map.put("loginUrl", loginUrl);
        map.put("changePasswordUrl", changePasswordUrl);

        map.put("contextPath", contextPath);

        String pubkeyStr = getServerPublicKeyBase64(request);
        if (pubkeyStr != null) {
            map.put("spubk", pubkeyStr);
        }

        return map;
    }

    @Override
    public KeyPairService getKeyPairService() {
        return keyPairService;
    }

    @Override
    public WebScriptCrypto getWebScriptCrypto() {
        return webScriptCrypto;
    }

    @Override
    public CmMessages getCmMessages() {
        return messageService;
    }
}
