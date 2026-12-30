package com.nowone.web.service.impl;

import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoggedInfoService;
import com.nowone.cm.tree.MenuNodeService;
import com.nowone.cm.tree.PathNodeService;
import com.nowone.cm.util.Base64Util;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.inter.ShareServerKeyInterService;
import com.nowone.web.cm.service.WebScriptCrypto;
import com.nowone.web.mvc.cm.http.service.abst.AbstractHttpModelService;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service("defaultHttpModelService")
public class DefaultHttpModelService extends AbstractHttpModelService {

    protected final HttpLoggedInfoService httpLoggendInfoService;

    protected final ShareServerKeyInterService shareServerKeyInterService;

    public DefaultHttpModelService(
            Environment env,
            CmMessages messageService,
            WebScriptCrypto webScriptCrypto,
            KeyPairService keyPairService,
            MenuNodeService menuNodeService,
            PathNodeService pathNodeService,
            @Value("${url.login:/login}") String loginUrl,
            @Value("${url.logout:/logout}") String logoutUrl,
            @Value("${url.change.password:/act/change/pw}") String changePasswordUrl,
            @Value("${ssx.graphql.enc:false}") boolean encGql,
            @Value("${main.js.version:2.0.0}") String mainJsVersion,
            @Value("${main.file.version:202502200001}") String mainFileVersion,
            @Value("${ext.js.version:}") String extJsVersion,
            HttpLoggedInfoService httpLoggendInfoService,
            ShareServerKeyInterService shareServerKeyInterService) {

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

        this.httpLoggendInfoService = httpLoggendInfoService;
        this.shareServerKeyInterService = shareServerKeyInterService;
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
        return httpLoggendInfoService.loginUser(request);
    }

    @Override
    public boolean isLogin(HttpServletRequest request) {
        return httpLoggendInfoService.isLogin(request);
    }
}
