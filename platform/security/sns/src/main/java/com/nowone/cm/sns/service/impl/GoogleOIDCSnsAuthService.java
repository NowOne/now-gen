package com.nowone.cm.sns.service.impl;

import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.abst.AbstractOIDCSnsAuthService;

/**
 * google openid
 * https://accounts.google.com/.well-known/openid-configuration
 * @author nowone
 *
 */
public class GoogleOIDCSnsAuthService extends AbstractOIDCSnsAuthService {

    public GoogleOIDCSnsAuthService(String clientId, String clientSecret, String redirectUrlPrefix) {
        this(clientId, clientSecret, "https://accounts.google.com", "openid profile email", redirectUrlPrefix);
    }

    public GoogleOIDCSnsAuthService(
            String clientId, String clientSecret, String issurUrl, String scope, String redirectUrlPrefix) {
        this(clientId, clientSecret, issurUrl, scope, redirectUrlPrefix, 7);
    }

    public GoogleOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            int refreshTime) {
        this(clientId, clientSecret, issurUrl, scope, redirectUrlPrefix, refreshTime, SnsAuthOptions.defaults());
    }

    /** 기본 생성자 계약을 유지하면서 신뢰 알고리즘·제한 시간을 지정한다. */
    public GoogleOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            int refreshTime,
            SnsAuthOptions snsAuthOptions) {
        super(clientId, clientSecret, issurUrl, scope, redirectUrlPrefix, refreshTime, snsAuthOptions);
    }

    @Override
    public String getSnsSite() {
        return "google";
    }
}
