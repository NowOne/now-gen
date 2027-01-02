package com.nowone.web.admin.http.service.impl;

import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoggedInfoService;
import com.nowone.cm.service.AttachmentLink;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.tree.MenuNodeService;
import com.nowone.cm.tree.PathNodeService;
import com.nowone.cm.util.Base64Util;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.inter.ShareServerKeyInterService;
import com.nowone.web.cm.service.WebScriptCrypto;
import com.nowone.web.mvc.cm.http.service.abst.AbstractHttpModelService;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service("defaultAdminHttpModelService")
public class DefaultAdminHttpModelService extends AbstractHttpModelService {

    protected final HttpLoggedInfoService httpLoginInfoInterService;

    private final CmClientResolver cmClientResolver;
    private final boolean attachmentEnabled;

    protected final ShareServerKeyInterService shareServerKeyInterService;

    public DefaultAdminHttpModelService(
            CmClientResolver cmClientResolver,
            Environment env,
            CmMessages messageService,
            WebScriptCrypto webScriptCrypto,
            KeyPairService keyPairService,
            MenuNodeService menuNodeService,
            PathNodeService pathNodeService,
            @Value("${url.admin.login:/mng/login}") String loginUrl,
            @Value("${url.admin.logout:/adm/logout}") String logoutUrl,
            @Value("${url.admin.change.password:/adm/change/pw}") String changePasswordUrl,
            @Value("${ssx.graphql.enc:false}") boolean encGql,
            @Value("${main.js.version:2.0.0}") String mainJsVersion,
            @Value("${main.file.version:202502200001}") String mainFileVersion,
            @Value("${ext.js.version:}") String extJsVersion,
            @Qualifier("adminHttpLoggedInfoService") HttpLoggedInfoService httpLoginInfoInterService,
            ShareServerKeyInterService shareServerKeyInterService,
            Optional<AttachmentLink> attachmentLink) {

        super(
                env,
                messageService,
                webScriptCrypto,
                keyPairService,
                menuNodeService,
                pathNodeService,
                loginUrl,
                logoutUrl,
                changePasswordUrl,
                encGql,
                mainJsVersion,
                mainFileVersion,
                extJsVersion);

        this.httpLoginInfoInterService = httpLoginInfoInterService;
        this.cmClientResolver = cmClientResolver;
        this.attachmentEnabled = env.matchesProfiles("http-upload") && attachmentLink.isPresent();
        this.shareServerKeyInterService = shareServerKeyInterService;
    }

    /** Client는 관리자 서비스 설정에서, 회사는 로그인한 사용자의 소속에서만 정한다. */
    @Override
    public Map<String, Object> getRequestInfo(HttpServletRequest request) {
        Map<String, Object> values = super.getRequestInfo(request);
        CmUserInfo user = getLoginInfo(request);
        String clientOid = user == null ? null : cmClientResolver.resolve(user.getOid(), null);
        values.put("clientOid", clientOid);
        values.putAll(formats(env, user, clientOid));
        values.put("clientViews", clientViews(env, user, clientOid));
        values.put("clientZone", clientOid == null ? "" : getProperty("ssx.client.zone." + clientOid, ""));
        values.put("attachmentEnabled", user != null && attachmentEnabled);
        values.put("noticeEnabled", user != null && env.matchesProfiles("notice-jpa"));
        values.put("gridEngines", getProperty("ssx.web.grid.engines", ""));
        values.put("solutionViews", getProperty("ssx.web.views.solution", ""));
        values.put("draftPolicy", getProperty("ssx.web.drafts", ""));
        values.put("studioAi", getProperty("ssx.web.studio.ai", "false"));
        values.put("pagePolicies", getProperty("ssx.web.grid.page-policies", ""));
        values.put("systemZone", getProperty("ssx.default.zone", ""));
        values.put("clientLocale", clientOid == null ? "" : getProperty("ssx.client.locale." + clientOid, ""));
        values.put("systemLocale", getProperty("ssx.default.locale", "en"));
        if (user != null && user.getCompOid() != null) {
            values.put("companyViews", getProperty("ssx.web.views.company." + user.getCompOid(), ""));
            if (user.getRoleList() != null) {
                values.put(
                        "roleViews",
                        user.getRoleList().stream()
                                .sorted()
                                .map(role -> getProperty("ssx.web.views.role." + role, ""))
                                .filter(view -> !view.isBlank())
                                .findFirst()
                                .orElse(""));
            }
            values.put("userZone", getProperty("ssx.user.zone." + user.getOid(), ""));
            values.put("companyZone", getProperty("ssx.company.zone." + user.getCompOid(), ""));
            values.put("companyLocale", getProperty("ssx.company.locale." + user.getCompOid(), ""));
        }
        return values;
    }

    static String clientViews(Environment env, CmUserInfo user, String clientOid) {
        if (user == null
                || user.getOid() == null
                || user.getOid().isBlank()
                || user.getCompOid() == null
                || user.getCompOid().isBlank()
                || clientOid == null
                || clientOid.isBlank()) return "";
        return env.getProperty("ssx.web.views.client." + user.getCompOid() + "." + clientOid, "");
    }

    // 요청 매개변수로 회사나 Client를 선택할 수 없다.
    static Map<String, String> formats(Environment env, CmUserInfo user, String clientOid) {
        if (user == null
                || user.getOid() == null
                || user.getOid().isBlank()
                || user.getCompOid() == null
                || user.getCompOid().isBlank()) return Map.of();
        String company = user.getCompOid();
        return Map.of(
                "companyFormats",
                env.getProperty("ssx.web.formats.company." + company, ""),
                "clientFormats",
                clientOid == null || clientOid.isBlank()
                        ? ""
                        : env.getProperty("ssx.web.formats.client." + company + "." + clientOid, ""));
    }

    @Override
    public String getServerPublicKeyBase64(HttpServletRequest request) {
        CmUserInfo loginInfo = getLoginInfo(request);

        if (loginInfo == null) {
            return null;
        }

        ShareServerKey.DTO keyDTO = shareServerKeyInterService.getEncrypt();

        String pubKeyStr = keyDTO.getPublicKey();

        return Base64Util.base64UrlToBase64(pubKeyStr);
    }

    @Override
    public CmUserInfo getLoginInfo(HttpServletRequest request) {
        return httpLoginInfoInterService.loginUser(request);
    }

    @Override
    public boolean isLogin(HttpServletRequest request) {
        return httpLoginInfoInterService.isLogin(request);
    }
}
