package com.nowone.cm.sns.service.impl;

import com.nimbusds.oauth2.sdk.token.Tokens;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.sns.service.abst.AbstractOauthSnsAuthService;
import java.util.HashMap;
import java.util.Map;

public class GithubOauthSnsAuthService extends AbstractOauthSnsAuthService {

    public GithubOauthSnsAuthService(String clientId, String clientSecret, String redirectUrlPrefix) {
        this(clientId, clientSecret, redirectUrlPrefix, SnsAuthOptions.defaults());
    }

    /** GitHub의 기존 endpoint·scope·User-Agent를 유지하면서 제한 시간을 지정한다. */
    public GithubOauthSnsAuthService(
            String clientId, String clientSecret, String redirectUrlPrefix, SnsAuthOptions snsAuthOptions) {
        super(
                clientId,
                clientSecret,
                "https://github.com/login/oauth/authorize",
                "https://github.com/login/oauth/access_token",
                "https://api.github.com/user",
                redirectUrlPrefix,
                snsAuthOptions);
    }

    @Override
    protected Map<String, String> getUserInfoHeaderMap(String code, String state) {
        Map<String, String> headers = new HashMap<>(super.getUserInfoHeaderMap(code, state));
        headers.put("User-Agent", "now-msa-sns");
        return headers;
    }

    @Override
    protected SnsUserInfo convertProfileToUserInfo(Tokens tokens, Map<String, Object> profile) {
        return convertIdProfile(tokens, profile);
    }

    @Override
    public String getAuthUrl(String state, String nonce) {
        return authorizationPrefix() + "&scope=read:user&state=" + state + redirectParameter();
    }

    @Override
    public String getSnsSite() {

        return "github";
    }
}
