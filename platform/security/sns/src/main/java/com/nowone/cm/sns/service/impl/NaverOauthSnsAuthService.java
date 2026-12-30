package com.nowone.cm.sns.service.impl;

import com.nimbusds.oauth2.sdk.token.Tokens;
import com.nimbusds.openid.connect.sdk.claims.UserInfo;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.sns.service.abst.AbstractOauthSnsAuthService;
import java.util.Map;

public class NaverOauthSnsAuthService extends AbstractOauthSnsAuthService {

    public NaverOauthSnsAuthService(String clientId, String clientSecret, String redirectUrlPrefix) {
        this(clientId, clientSecret, redirectUrlPrefix, SnsAuthOptions.defaults());
    }

    /** Naver OAuth의 토큰·프로필 통신 제한 시간을 지정한다. */
    public NaverOauthSnsAuthService(
            String clientId, String clientSecret, String redirectUrlPrefix, SnsAuthOptions snsAuthOptions) {
        super(
                clientId,
                clientSecret,
                "https://nid.naver.com/oauth2.0/authorize",
                "https://nid.naver.com/oauth2.0/token",
                "https://openapi.naver.com/v1/nid/me",
                redirectUrlPrefix,
                snsAuthOptions);
    }

    public NaverOauthSnsAuthService(
            String clientId,
            String clientSecret,
            String authUrl,
            String tokenUrl,
            String userInfoUrl,
            String redirectUrlPrefix) {
        super(clientId, clientSecret, authUrl, tokenUrl, userInfoUrl, redirectUrlPrefix);
    }

    /** 사용자 정의 endpoint와 동일한 통신 옵션을 토큰·프로필 요청에 적용한다. */
    public NaverOauthSnsAuthService(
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
    public String getSnsSite() {
        return "naver";
    }

    @Override
    protected SnsUserInfo convertToUserInfo(Tokens tokens, UserInfo userInfo) {
        return convertProfileToUserInfo(tokens, userInfo.toJSONObject());
    }

    @Override
    protected SnsUserInfo convertProfileToUserInfo(Tokens tokens, Map<String, Object> profile) {
        if (!"00".equals(profile.get("resultcode"))) {
            throw new IllegalArgumentException("Naver profile request failed");
        }
        Map<?, ?> response = optionalProfileObject(profile.get("response"));
        return new SnsUserInfo(
                getSnsSite(),
                tokens.toJSONObject(),
                requireProfileId(response.get("id")),
                optionalProfileText(response.get("email")),
                optionalProfileText(response.get("name")),
                profile);
    }
}
