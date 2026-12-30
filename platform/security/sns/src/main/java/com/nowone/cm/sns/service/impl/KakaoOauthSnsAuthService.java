package com.nowone.cm.sns.service.impl;

import com.nimbusds.oauth2.sdk.token.Tokens;
import com.nimbusds.openid.connect.sdk.claims.UserInfo;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.sns.service.abst.AbstractOauthSnsAuthService;
import java.util.HashMap;
import java.util.Map;

public class KakaoOauthSnsAuthService extends AbstractOauthSnsAuthService {

    public KakaoOauthSnsAuthService(String clientId, String clientSecret, String redirectUrlPrefix) {
        this(clientId, clientSecret, redirectUrlPrefix, SnsAuthOptions.defaults());
    }

    /** Kakao OAuth의 토큰·프로필 통신 제한 시간을 지정한다. */
    public KakaoOauthSnsAuthService(
            String clientId, String clientSecret, String redirectUrlPrefix, SnsAuthOptions snsAuthOptions) {
        super(
                clientId,
                clientSecret,
                "https://kauth.kakao.com/oauth/authorize",
                "https://kauth.kakao.com/oauth/token",
                "https://kapi.kakao.com/v2/user/me",
                redirectUrlPrefix,
                snsAuthOptions);
    }

    public KakaoOauthSnsAuthService(
            String clientId,
            String clientSecret,
            String authUrl,
            String tokenUrl,
            String userInfoUrl,
            String redirectUrlPrefix) {
        super(clientId, clientSecret, authUrl, tokenUrl, userInfoUrl, redirectUrlPrefix);
    }

    /** 사용자 정의 endpoint와 동일한 통신 옵션을 토큰·프로필 요청에 적용한다. */
    public KakaoOauthSnsAuthService(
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
        return "kakao";
    }

    @Override
    protected SnsUserInfo convertToUserInfo(Tokens tokens, UserInfo userInfo) {
        return convertProfileToUserInfo(tokens, userInfo.toJSONObject());
    }

    @Override
    protected SnsUserInfo convertProfileToUserInfo(Tokens tokens, Map<String, Object> profile) {
        Map<?, ?> account = optionalProfileObject(profile.get("kakao_account"));
        Map<?, ?> accountProfile = optionalProfileObject(account.get("profile"));
        String name = optionalProfileText(account.get("name"));
        if (name == null) {
            name = optionalProfileText(accountProfile.get("nickname"));
        }
        // 기존 infoMap의 kakao_account 경계를 유지하되 선택 중첩 객체도 그대로 보존한다.
        Map<String, Object> infoMap = new HashMap<>();
        for (Map.Entry<?, ?> entry : account.entrySet()) {
            if (entry.getKey() instanceof String key) {
                infoMap.put(key, entry.getValue());
            }
        }
        return new SnsUserInfo(
                getSnsSite(),
                tokens.toJSONObject(),
                requireProfileId(profile.get("id")),
                optionalProfileText(account.get("email")),
                name,
                infoMap);
    }
}
