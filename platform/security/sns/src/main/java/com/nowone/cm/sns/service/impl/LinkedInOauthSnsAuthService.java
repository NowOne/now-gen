package com.nowone.cm.sns.service.impl;

import com.nimbusds.oauth2.sdk.token.Tokens;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.sns.service.abst.AbstractOauthSnsAuthService;
import java.util.Map;

public class LinkedInOauthSnsAuthService extends AbstractOauthSnsAuthService {

    public LinkedInOauthSnsAuthService(String clientId, String clientSecret, String redirectUrlPrefix) {
        this(clientId, clientSecret, redirectUrlPrefix, SnsAuthOptions.defaults());
    }

    /** LinkedIn 레거시 API와 site 문자열을 유지하면서 제한 시간을 지정한다. */
    public LinkedInOauthSnsAuthService(
            String clientId, String clientSecret, String redirectUrlPrefix, SnsAuthOptions snsAuthOptions) {
        super(
                clientId,
                clientSecret,
                "https://www.linkedin.com/oauth/v2/authorization",
                "https://www.linkedin.com/oauth/v2/accessToken",
                "https://api.linkedin.com/v2/me",
                redirectUrlPrefix,
                snsAuthOptions);
    }

    public LinkedInOauthSnsAuthService(
            String clientId,
            String clientSecret,
            String authUrl,
            String tokenUrl,
            String userInfoUrl,
            String redirectUrlPrefix) {
        super(clientId, clientSecret, authUrl, tokenUrl, userInfoUrl, redirectUrlPrefix);
    }

    /** 사용자 정의 endpoint와 동일한 통신 옵션을 토큰·프로필 요청에 적용한다. */
    public LinkedInOauthSnsAuthService(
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
    protected SnsUserInfo convertProfileToUserInfo(Tokens tokens, Map<String, Object> profile) {
        return convertIdProfile(tokens, profile);
    }

    @Override
    public String getSnsSite() {
        return "LinkedIn";
    }

    @Override
    public String getAuthUrl(String state, String nonce) {
        return authorizationPrefix() + redirectParameter() + "&state=" + state + "&scope=r_liteprofile";
    }
}
