package com.nowone.cm.sns.service.impl;

import com.nimbusds.oauth2.sdk.auth.ClientAuthentication;
import com.nimbusds.oauth2.sdk.auth.ClientSecretBasic;
import com.nimbusds.oauth2.sdk.auth.ClientSecretPost;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.abst.AbstractOIDCSnsAuthService;

public class KakaoOIDCSnsAuthService extends AbstractOIDCSnsAuthService {

    private String kakaoClientSend = "basic";

    public KakaoOIDCSnsAuthService(
            String clientId, String clientSecret, String redirectUrlPrefix, String kakaoClientSend) {
        this(
                clientId,
                clientSecret,
                "https://kauth.kakao.com",
                "openid account_email",
                redirectUrlPrefix,
                kakaoClientSend);
    }

    public KakaoOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            String kakaoClientSend) {
        this(clientId, clientSecret, issurUrl, scope, redirectUrlPrefix, 7, kakaoClientSend);
    }

    public KakaoOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            int refreshTime,
            String kakaoClientSend) {
        this(
                clientId,
                clientSecret,
                issurUrl,
                scope,
                redirectUrlPrefix,
                refreshTime,
                kakaoClientSend,
                SnsAuthOptions.defaults());
    }

    /** 기본 생성자 계약을 유지하면서 신뢰 알고리즘·제한 시간을 지정한다. */
    public KakaoOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            int refreshTime,
            String kakaoClientSend,
            SnsAuthOptions snsAuthOptions) {
        super(clientId, clientSecret, issurUrl, scope, redirectUrlPrefix, refreshTime, snsAuthOptions);
        this.kakaoClientSend = kakaoClientSend;
    }

    protected String getKakaoClientSend() {

        return this.kakaoClientSend;
    }

    protected ClientAuthentication getClientAuthentication() {
        if (this.clientAuthentication == null) {

            if (getKakaoClientSend().equals("post")) {
                this.clientAuthentication = new ClientSecretPost(getOidcClient(), getOidcSecret());

                return this.clientAuthentication;
            }

            this.clientAuthentication = new ClientSecretBasic(getOidcClient(), getOidcSecret());
        }

        return this.clientAuthentication;
    }

    @Override
    public String getSnsSite() {
        return "kakao";
    }
}
