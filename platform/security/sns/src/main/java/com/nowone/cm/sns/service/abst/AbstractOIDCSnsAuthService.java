package com.nowone.cm.sns.service.abst;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.RemoteJWKSet;
import com.nimbusds.jose.proc.BadJOSEException;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jose.util.DefaultResourceRetriever;
import com.nimbusds.jose.util.ResourceRetriever;
import com.nimbusds.jwt.JWT;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.oauth2.sdk.AuthorizationCode;
import com.nimbusds.oauth2.sdk.AuthorizationCodeGrant;
import com.nimbusds.oauth2.sdk.AuthorizationGrant;
import com.nimbusds.oauth2.sdk.ResponseType;
import com.nimbusds.oauth2.sdk.Scope;
import com.nimbusds.oauth2.sdk.TokenRequest;
import com.nimbusds.oauth2.sdk.TokenResponse;
import com.nimbusds.oauth2.sdk.auth.ClientAuthentication;
import com.nimbusds.oauth2.sdk.auth.ClientSecretBasic;
import com.nimbusds.oauth2.sdk.auth.Secret;
import com.nimbusds.oauth2.sdk.http.HTTPRequest;
import com.nimbusds.oauth2.sdk.http.HTTPResponse;
import com.nimbusds.oauth2.sdk.id.ClientID;
import com.nimbusds.oauth2.sdk.id.Issuer;
import com.nimbusds.oauth2.sdk.id.State;
import com.nimbusds.openid.connect.sdk.AuthenticationRequest;
import com.nimbusds.openid.connect.sdk.Nonce;
import com.nimbusds.openid.connect.sdk.OIDCTokenResponse;
import com.nimbusds.openid.connect.sdk.OIDCTokenResponseParser;
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata;
import com.nimbusds.openid.connect.sdk.token.OIDCTokens;
import com.nimbusds.openid.connect.sdk.validators.IDTokenValidator;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.text.ParseException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractOIDCSnsAuthService extends AbstractSnsAuthService {

    private final Logger logger = LoggerFactory.getLogger(AbstractOIDCSnsAuthService.class);

    protected OIDCProviderMetadata opMetadata;

    protected String clientId = null;

    protected String clientSecret = null;

    protected String issuerUrl = null;

    protected String redirectUrlPrefix = null;

    protected String scope = "openid profile email";

    /// oidc 객체 저장
    protected Issuer oidcIssuer = null;

    protected ClientID oidcClient = null;

    protected URI callbackURI = null;

    protected Scope oidcScope = null;

    protected Secret oidcSecret = null;

    protected ClientAuthentication clientAuthentication = null;

    protected long cacheTime = 0L;

    protected int refreshTime = 7; // (하루) 새로운 정보를 받아 온다. (86400000)

    protected final SnsAuthOptions snsAuthOptions;

    private ValidationSnapshot validationSnapshot;

    private final ThreadLocal<ValidationSnapshot> requestValidationSnapshot = new ThreadLocal<>();

    /** metadata 객체 동일성이 아니라 실제 신뢰 설정/endpoint 값으로 generation을 구분한다. */
    private record ValidationFingerprint(
            Issuer issuer,
            String configuredIssuer,
            ClientID client,
            URI jwksUri,
            Set<JWSAlgorithm> advertisedAlgorithms,
            Set<JWSAlgorithm> trustedAlgorithms,
            URI authorizationEndpoint,
            URI tokenEndpoint,
            URI callback,
            String scope) {}

    /** 메타데이터와 검증기를 같은 잠금 아래 교체하여 요청이 서로 다른 설정을 섞지 않게 한다. */
    private record ValidationSnapshot(ValidationFingerprint fingerprint, IDTokenValidator validator) {}

    public AbstractOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issuerUrl,
            String scope,
            String redirectUrlPrefix,
            int refreshTime) {
        this(clientId, clientSecret, issuerUrl, scope, redirectUrlPrefix, refreshTime, SnsAuthOptions.defaults());
    }

    /** 기존 생성자를 유지하면서 신뢰 알고리즘과 제한 시간을 명시적으로 설정한다. */
    public AbstractOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issuerUrl,
            String scope,
            String redirectUrlPrefix,
            int refreshTime,
            SnsAuthOptions snsAuthOptions) {

        this.snsAuthOptions = Objects.requireNonNull(snsAuthOptions, "snsAuthOptions");
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.issuerUrl = issuerUrl;
        this.redirectUrlPrefix = redirectUrlPrefix;

        this.refreshTime = refreshTime;
        if (refreshTime < 1) {
            this.refreshTime = 1;
        }

        this.scope = scope;
        if (this.scope == null) {
            this.scope = "openid";
        }

        // 하위 공급자의 tenant/인증 방식 필드가 설정되기 전 가상 메서드를 호출하지 않는다.
    }

    protected synchronized void init() {

        if (isValidConfig()) {
            return;
        }

        try {

            Issuer issuer = new Issuer(getIssuerUrl());

            this.opMetadata = OIDCProviderMetadata.resolve(
                    issuer, snsAuthOptions.connectTimeoutMillis(), snsAuthOptions.readTimeoutMillis());

            // 가져온 사간
            cacheTime = System.currentTimeMillis();

        } catch (Exception e) {
            throw snsFailure("oidc-discovery", e);
        }
    }

    /** 하위 공급자 설정이 끝난 최초 요청에서 discovery와 검증기를 함께 준비한다. */
    protected final synchronized void ensureInitialized() {
        snapshot();
    }

    private synchronized ValidationSnapshot snapshot() {
        init();
        if (opMetadata == null || opMetadata.getJWKSetURI() == null || opMetadata.getIDTokenJWSAlgs() == null) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        }
        try {
            Issuer validationIssuer = getValidationIssuer(opMetadata);
            ValidationFingerprint fingerprint = new ValidationFingerprint(
                    validationIssuer,
                    getIssuerUrl(),
                    getOidcClient(),
                    opMetadata.getJWKSetURI(),
                    Set.copyOf(opMetadata.getIDTokenJWSAlgs()),
                    Set.copyOf(snsAuthOptions.allowedAlgorithms()),
                    opMetadata.getAuthorizationEndpointURI(),
                    opMetadata.getTokenEndpointURI(),
                    getCallbackURI(),
                    getScope());
            if (validationSnapshot != null && validationSnapshot.fingerprint().equals(fingerprint)) {
                return validationSnapshot;
            }
            Set<JWSAlgorithm> algorithms = new HashSet<>(snsAuthOptions.allowedAlgorithms());
            algorithms.retainAll(fingerprint.advertisedAlgorithms());
            if (algorithms.isEmpty()) {
                throw new CmException(CmErrorCode.SNS_FAILED);
            }
            RemoteJWKSet<SecurityContext> remoteJWKSet =
                    new RemoteJWKSet<>(fingerprint.jwksUri().toURL(), getJwkResourceRetriever(validationIssuer));
            JWSVerificationKeySelector<SecurityContext> selector =
                    new JWSVerificationKeySelector<>(Set.copyOf(algorithms), remoteJWKSet);
            IDTokenValidator validator = new IDTokenValidator(validationIssuer, fingerprint.client(), selector, null);
            // 경계 밖으로 만료 유예를 늘리지 않는다. exp 자체는 Nimbus 필수 claim 검사가 담당한다.
            validator.setMaxClockSkew(0);
            validationSnapshot = new ValidationSnapshot(fingerprint, validator);
            return validationSnapshot;
        } catch (CmException e) {
            throw e;
        } catch (Exception e) {
            throw snsFailure("oidc-validator-initialization", e);
        }
    }

    /** 신뢰 설정과 metadata를 대조한 검증 issuer만 반환한다. 공급자 확장은 비교를 강화할 때만 사용한다. */
    protected Issuer getValidationIssuer(OIDCProviderMetadata metadata) {
        Issuer configuredIssuer = getOidcIssuer();
        if (!configuredIssuer.equals(metadata.getIssuer())) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        }
        return configuredIssuer;
    }

    /** 현재 검증 요청이 고정한 issuer를 반환한다. 동시 refresh의 새 generation과 혼합하지 않는다. */
    protected final Issuer getRequestValidationIssuer() {
        ValidationSnapshot snapshot = requestValidationSnapshot.get();
        return (snapshot == null ? snapshot() : snapshot).fingerprint().issuer();
    }

    /** 신뢰 metadata의 JWKS 조회에만 사용한다. 공급자별 키 범위 제한을 서명 검증 전에 추가할 수 있다. */
    protected ResourceRetriever getJwkResourceRetriever(Issuer validationIssuer) {
        return new DefaultResourceRetriever(snsAuthOptions.connectTimeoutMillis(), snsAuthOptions.readTimeoutMillis());
    }

    /** Nimbus 필수 검증 성공 후에만 호출하는 추가 거부 정책이며 기본 검증을 대체하지 않는다. */
    protected void validateVerifiedClaims(JWTClaimsSet claimsSet) {
        // 표준 OIDC 공급자에는 추가 tenant claim 정책이 없다.
    }

    /** 설정된 HTTP 요청을 전송한다. 로컬 fixture에서는 전송 경계만 교체할 수 있다. */
    protected HTTPResponse sendHttpRequest(HTTPRequest httpRequest) throws IOException {
        return httpRequest.send();
    }

    /**
     * 이미 config를 데이타를 가져오고 cache시간이 지나지 않었으면
     * @return
     */
    protected boolean isValidConfig() {

        if (opMetadata == null) {
            return false;
        }

        long curTime = System.currentTimeMillis();
        long checkTime = cacheTime + (refreshTime * CmConst.MILLIS_PER_DAY);

        if (curTime > checkTime) {
            return false;
        }

        return true;
    }

    protected String getIssuerUrl() {
        return issuerUrl;
    }

    protected String getScope() {
        return scope;
    }

    @Override
    public String getClientId() {
        return this.clientId;
    }

    protected String getClientSecret() {
        return this.clientSecret;
    }

    protected String getRedirectUri() {

        if (redirectUrlPrefix.endsWith("/")) {
            return this.redirectUrlPrefix + getSnsSite();
        }

        return this.redirectUrlPrefix + "/" + getSnsSite();
    }

    protected Issuer getOidcIssuer() {
        if (this.oidcIssuer == null || !this.oidcIssuer.getValue().equals(getIssuerUrl())) {
            this.oidcIssuer = new Issuer(this.getIssuerUrl());
        }

        return this.oidcIssuer;
    }

    protected ClientID getOidcClient() {
        if (this.oidcClient == null || !this.oidcClient.getValue().equals(getClientId())) {
            this.oidcClient = new ClientID(getClientId());
            this.clientAuthentication = null;
        }

        return this.oidcClient;
    }

    protected Secret getOidcSecret() {
        if (this.oidcSecret == null || !this.oidcSecret.getValue().equals(getClientSecret())) {
            this.oidcSecret = new Secret(getClientSecret());
            this.clientAuthentication = null;
        }

        return this.oidcSecret;
    }

    protected URI getCallbackURI() throws URISyntaxException {
        if (this.callbackURI == null || !this.callbackURI.toString().equals(getRedirectUri())) {
            this.callbackURI = new URI(getRedirectUri());
        }

        return this.callbackURI;
    }

    protected Scope getOidcScope() {
        if (this.oidcScope == null || !this.oidcScope.toString().equals(getScope())) {
            this.oidcScope = Scope.parse(getScope());
        }

        return this.oidcScope;
    }

    protected ClientAuthentication getClientAuthentication() {
        if (this.clientAuthentication == null) {
            this.clientAuthentication = new ClientSecretBasic(getOidcClient(), getOidcSecret());
        }

        return this.clientAuthentication;
    }

    @Override
    public String getAuthUrl(String stateValue, String nonceValue) {
        try {

            ValidationSnapshot snapshot = snapshot();
            requireNonce(nonceValue);

            State state = new State(stateValue);

            Nonce nonce = new Nonce(nonceValue);

            URI endpointURI = snapshot.fingerprint().authorizationEndpoint();

            AuthenticationRequest request = new AuthenticationRequest.Builder(
                            new ResponseType("code"),
                            Scope.parse(snapshot.fingerprint().scope()),
                            snapshot.fingerprint().client(),
                            snapshot.fingerprint().callback())
                    .endpointURI(endpointURI)
                    .state(state)
                    .nonce(nonce)
                    .build();

            String authUrl = request.toURI().toString();

            logger.debug("SNS OIDC authorization request prepared");

            return authUrl;
        } catch (CmException e) {
            throw e;
        } catch (Exception e) {
            throw snsFailure("oidc-authorization", e);
        }
    }

    protected void validateTokenSign(JWT idToken, String nonceValue) {
        ValidationSnapshot snapshot = requestValidationSnapshot.get();
        validateToken(idToken, nonceValue, snapshot == null ? snapshot() : snapshot);
    }

    private void requireNonce(String nonceValue) {
        if (nonceValue == null || nonceValue.isBlank()) {
            throw new CmException(CmErrorCode.SNS_NONCE_INVALID);
        }
    }

    private void validateToken(JWT idToken, String nonceValue, ValidationSnapshot snapshot) {
        requireNonce(nonceValue);
        if (!(idToken instanceof SignedJWT)) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        }
        try {
            String subject = snapshot.validator()
                    .validate(idToken, new Nonce(nonceValue))
                    .getSubject()
                    .getValue();
            if (subject.isBlank()) {
                throw new CmException(CmErrorCode.SNS_FAILED);
            }
        } catch (CmException e) {
            throw e;
        } catch (BadJOSEException e) {
            // 잘못된 서명이나 요청과 맞지 않는 클레임은 인증 거절로 처리한다.
            throw CmException.builder()
                    .errorCode(CmErrorCode.SNS_FAILED)
                    .statusCode(400)
                    .cause(snsFailure("oidc-token-validation", e).getCause())
                    .build();
        } catch (Exception e) {
            throw snsFailure("oidc-token-validation", e);
        }
    }

    /**
     * sns 정보 가져온다.
     * @param oidcTokens
     * @return
     * @throws ParseException
     */
    protected SnsUserInfo getSnsUserInfo(OIDCTokens oidcTokens) throws ParseException {
        String idTokenString = oidcTokens.getIDTokenString();
        JWT idToken = oidcTokens.getIDToken();

        JWTClaimsSet claimsSet = idToken.getJWTClaimsSet();

        String subject = claimsSet.getSubject();
        String email = claimsSet.getStringClaim("email");
        String name = claimsSet.getStringClaim("name");

        Map<String, Object> tokenInfo = new HashMap<>();
        tokenInfo.put("token", idTokenString);

        return new SnsUserInfo(getSnsSite(), tokenInfo, subject, email, name, claimsSet.toJSONObject());
    }

    @Override
    public SnsUserInfo snsUserInfo(String codeValue, String stateValue, String nonceValue) {

        try {
            ValidationSnapshot snapshot = snapshot();
            requireNonce(nonceValue);
            AuthorizationCode code = new AuthorizationCode(codeValue);

            AuthorizationGrant codeGrant =
                    new AuthorizationCodeGrant(code, snapshot.fingerprint().callback());

            ClientAuthentication clientAuth = getClientAuthentication();

            URI tokenEndpoint = snapshot.fingerprint().tokenEndpoint();

            Scope scope = Scope.parse(snapshot.fingerprint().scope());

            TokenRequest request = new TokenRequest(tokenEndpoint, clientAuth, codeGrant, scope);

            HTTPRequest httpRequest = request.toHTTPRequest();
            httpRequest.setConnectTimeout(snsAuthOptions.connectTimeoutMillis());
            httpRequest.setReadTimeout(snsAuthOptions.readTimeoutMillis());

            getUserInfoHeaderMap(codeValue, stateValue).forEach(httpRequest::setHeader);

            TokenResponse tokenResponse = OIDCTokenResponseParser.parse(sendHttpRequest(httpRequest));

            if (!tokenResponse.indicatesSuccess()) {
                // 공급자의 error/error_description은 코드·토큰을 반사할 수 있으므로 전재하지 않는다.
                throw new CmException(CmErrorCode.SNS_FAILED);
            }

            OIDCTokenResponse successResponse = (OIDCTokenResponse) tokenResponse.toSuccessResponse();

            OIDCTokens oidcTokens = successResponse.getOIDCTokens();

            JWT idToken = oidcTokens.getIDToken();

            // 토큰 헤더가 신뢰 알고리즘을 선택하지 않는다. 성공한 동일 토큰만 기존 변환 훅으로 전달한다.
            validateToken(idToken, nonceValue, snapshot);
            ValidationSnapshot previousSnapshot = requestValidationSnapshot.get();
            requestValidationSnapshot.set(snapshot);
            try {
                // 필수 검증은 override로 우회할 수 없으며, 기존 확장 구현의 더 엄격한 거부 정책도 유지한다.
                validateTokenSign(idToken, nonceValue);
                // MS 추가 거부 정책도 요청을 시작한 검증 issuer에 고정한다.
                validateVerifiedClaims(idToken.getJWTClaimsSet());
            } finally {
                if (previousSnapshot == null) {
                    requestValidationSnapshot.remove();
                } else {
                    requestValidationSnapshot.set(previousSnapshot);
                }
            }

            return getSnsUserInfo(oidcTokens);

        } catch (CmException e) {
            throw e;
        } catch (Exception e) {
            throw snsFailure("oidc-callback", e);
        }
    }
}
