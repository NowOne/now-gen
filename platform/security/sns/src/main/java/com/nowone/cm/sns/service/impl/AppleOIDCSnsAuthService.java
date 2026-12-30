package com.nowone.cm.sns.service.impl;

import com.nimbusds.oauth2.sdk.ResponseMode;
import com.nimbusds.oauth2.sdk.ResponseType;
import com.nimbusds.oauth2.sdk.auth.ClientAuthentication;
import com.nimbusds.oauth2.sdk.auth.ClientSecretBasic;
import com.nimbusds.oauth2.sdk.auth.ClientSecretPost;
import com.nimbusds.oauth2.sdk.id.State;
import com.nimbusds.openid.connect.sdk.AuthenticationRequest;
import com.nimbusds.openid.connect.sdk.Nonce;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.abst.AbstractOIDCSnsAuthService;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AppleOIDCSnsAuthService extends AbstractOIDCSnsAuthService {
    private final Logger logger = LoggerFactory.getLogger(AppleOIDCSnsAuthService.class);

    private String appleClientSend = "basic";

    public AppleOIDCSnsAuthService(
            String clientId, String clientSecret, String redirectUrlPrefix, String appleClientSend) {
        this(clientId, clientSecret, "https://appleid.apple.com", "openid email", redirectUrlPrefix, appleClientSend);
    }

    public AppleOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            String appleClientSend) {
        this(clientId, clientSecret, issurUrl, scope, redirectUrlPrefix, 7, appleClientSend);
    }

    public AppleOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            int refreshTime,
            String appleClientSend) {
        this(
                clientId,
                clientSecret,
                issurUrl,
                scope,
                redirectUrlPrefix,
                refreshTime,
                appleClientSend,
                SnsAuthOptions.defaults());
    }

    /** 기본 생성자 계약을 유지하면서 신뢰 알고리즘·제한 시간을 지정한다. */
    public AppleOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            int refreshTime,
            String appleClientSend,
            SnsAuthOptions snsAuthOptions) {
        super(clientId, clientSecret, issurUrl, scope, redirectUrlPrefix, refreshTime, snsAuthOptions);
        this.appleClientSend = appleClientSend;
    }

    protected String getAppleClientSend() {

        return this.appleClientSend;
    }

    @Override
    public synchronized String getAuthUrl(String stateValue, String nonceValue) {
        try {

            ensureInitialized();
            if (nonceValue == null || nonceValue.isBlank()) {
                throw new CmException(CmErrorCode.SNS_NONCE_INVALID);
            }

            State state = new State(stateValue);

            Nonce nonce = new Nonce(nonceValue);

            URI endpointURI = opMetadata.getAuthorizationEndpointURI();

            AuthenticationRequest request = new AuthenticationRequest.Builder(
                            new ResponseType("code"), this.getOidcScope(), this.getOidcClient(), this.getCallbackURI())
                    .endpointURI(endpointURI)
                    .state(state)
                    .nonce(nonce)
                    .responseMode(ResponseMode.FORM_POST)
                    .build();

            String authUrl = request.toURI().toString();

            logger.debug("SNS Apple OIDC authorization request prepared");

            return authUrl;
        } catch (CmException e) {
            throw e;
        } catch (Exception e) {
            throw snsFailure("apple-oidc-authorization", e);
        }
    }

    @Override
    protected ClientAuthentication getClientAuthentication() {
        if (this.clientAuthentication == null) {

            if (getAppleClientSend().equals("post")) {
                this.clientAuthentication = new ClientSecretPost(getOidcClient(), getOidcSecret());
                return this.clientAuthentication;
            }

            this.clientAuthentication = new ClientSecretBasic(getOidcClient(), getOidcSecret());
        }

        return this.clientAuthentication;
    }

    @Override
    public String getSnsSite() {
        return "apple";
    }
}
