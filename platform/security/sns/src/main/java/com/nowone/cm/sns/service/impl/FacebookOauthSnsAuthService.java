package com.nowone.cm.sns.service.impl;

import com.nimbusds.oauth2.sdk.token.Tokens;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.sns.service.abst.AbstractOauthSnsAuthService;
import com.nowone.cm.util.UrlUtil;
import java.net.URI;
import java.util.Map;

public class FacebookOauthSnsAuthService extends AbstractOauthSnsAuthService {

    public FacebookOauthSnsAuthService(String clientId, String clientSecret, String redirectUrlPrefix) {
        this(clientId, clientSecret, redirectUrlPrefix, SnsAuthOptions.defaults());
    }

    /** 기존 API 버전과 scope를 유지하면서 토큰·프로필 제한 시간을 지정한다. */
    public FacebookOauthSnsAuthService(
            String clientId, String clientSecret, String redirectUrlPrefix, SnsAuthOptions snsAuthOptions) {
        super(
                clientId,
                clientSecret,
                "https://www.facebook.com/v12.0/dialog/oauth",
                "https://graph.facebook.com/v12.0/oauth/access_token",
                "https://graph.facebook.com/me",
                redirectUrlPrefix,
                snsAuthOptions);
    }

    public FacebookOauthSnsAuthService(
            String clientId,
            String clientSecret,
            String authUrl,
            String tokenUrl,
            String userInfoUrl,
            String redirectUrlPrefix) {
        super(clientId, clientSecret, authUrl, tokenUrl, userInfoUrl, redirectUrlPrefix);
    }

    /** 사용자 정의 endpoint와 동일한 통신 옵션을 토큰·프로필 요청에 적용한다. */
    public FacebookOauthSnsAuthService(
            String clientId,
            String clientSecret,
            String authUrl,
            String tokenUrl,
            String userInfoUrl,
            String redirectUrlPrefix,
            SnsAuthOptions snsAuthOptions) {
        super(clientId, clientSecret, authUrl, tokenUrl, userInfoUrl, redirectUrlPrefix, snsAuthOptions);
    }

    @Override
    protected URI getUserInfoEndpointURI() {
        return URI.create(UrlUtil.getUrl(getUserInfoUrl(), Map.of("fields", "id,name,email")));
    }

    @Override
    protected SnsUserInfo convertProfileToUserInfo(Tokens tokens, Map<String, Object> profile) {
        return convertIdProfile(tokens, profile);
    }

    @Override
    public String getAuthUrl(String state, String nonce) {
        return authorizationPrefix() + redirectParameter() + "&state=" + state;
    }

    @Override
    public String getSnsSite() {
        return "facebook";
    }
}
