package com.nowone.cm.sns.service.impl;

import com.nimbusds.oauth2.sdk.token.Tokens;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.sns.service.abst.AbstractOauthSnsAuthService;
import com.nowone.cm.util.UrlUtil;
import java.util.Map;

public class GoogleOauthSnsAuthService extends AbstractOauthSnsAuthService {

    public GoogleOauthSnsAuthService(String clientId, String clientSecret, String redirectUrlPrefix) {
        this(clientId, clientSecret, redirectUrlPrefix, SnsAuthOptions.defaults());
    }

    /** Google OAuth의 토큰·프로필 통신 제한 시간을 지정한다. */
    public GoogleOauthSnsAuthService(
            String clientId, String clientSecret, String redirectUrlPrefix, SnsAuthOptions snsAuthOptions) {
        super(
                clientId,
                clientSecret,
                "https://accounts.google.com/o/oauth2/v2/auth",
                "https://oauth2.googleapis.com/token",
                "https://openidconnect.googleapis.com/v1/userinfo",
                redirectUrlPrefix,
                snsAuthOptions);
    }

    public GoogleOauthSnsAuthService(
            String clientId,
            String clientSecret,
            String authUrl,
            String tokenUrl,
            String userInfoUrl,
            String redirectUrlPrefix) {
        super(clientId, clientSecret, authUrl, tokenUrl, userInfoUrl, redirectUrlPrefix);
    }

    /** 사용자 정의 endpoint와 동일한 통신 옵션을 토큰·프로필 요청에 적용한다. */
    public GoogleOauthSnsAuthService(
            String clientId,
            String clientSecret,
            String authUrl,
            String tokenUrl,
            String userInfoUrl,
            String redirectUrlPrefix,
            SnsAuthOptions snsAuthOptions) {
        super(clientId, clientSecret, authUrl, tokenUrl, userInfoUrl, redirectUrlPrefix, snsAuthOptions);
    }

    /**
     * 기존 확장 호환용 훅. OAuth 프로필 경로는 ID Token을 사용하지 않는다.
     */
    protected boolean isIdToken() {
        return true;
    }

    @Override
    protected SnsUserInfo convertProfileToUserInfo(Tokens tokens, Map<String, Object> profile) {
        Object subject = profile.get("sub");
        if (!(subject instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException("Google profile requires a string subject");
        }
        return new SnsUserInfo(
                getSnsSite(),
                tokens.toJSONObject(),
                text,
                optionalProfileText(profile.get("email")),
                optionalProfileText(profile.get("name")),
                profile);
    }

    @Override
    public String getSnsSite() {
        return "google";
    }

    @Override
    public String getAuthUrl(String state, String nonce) {
        return super.getAuthUrl(state, nonce) + "&scope=" + UrlUtil.encode("openid email");
    }
}
