package com.nowone.cm.sns.service.abst;

import com.nimbusds.oauth2.sdk.AuthorizationCode;
import com.nimbusds.oauth2.sdk.AuthorizationCodeGrant;
import com.nimbusds.oauth2.sdk.AuthorizationGrant;
import com.nimbusds.oauth2.sdk.Scope;
import com.nimbusds.oauth2.sdk.TokenRequest;
import com.nimbusds.oauth2.sdk.TokenResponse;
import com.nimbusds.oauth2.sdk.auth.ClientAuthentication;
import com.nimbusds.oauth2.sdk.auth.ClientSecretBasic;
import com.nimbusds.oauth2.sdk.auth.Secret;
import com.nimbusds.oauth2.sdk.http.HTTPRequest;
import com.nimbusds.oauth2.sdk.http.HTTPResponse;
import com.nimbusds.oauth2.sdk.id.ClientID;
import com.nimbusds.oauth2.sdk.token.BearerAccessToken;
import com.nimbusds.oauth2.sdk.token.Tokens;
import com.nimbusds.openid.connect.sdk.UserInfoRequest;
import com.nimbusds.openid.connect.sdk.claims.UserInfo;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.util.UrlUtil;
import java.math.BigInteger;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minidev.json.JSONObject;
import net.minidev.json.parser.JSONParser;

public abstract class AbstractOauthSnsAuthService extends AbstractSnsAuthService {

    protected final SnsAuthOptions snsAuthOptions;

    protected String clientId = null;

    protected String clientSecret = null;

    protected String authUrl = null;

    protected String tokenUrl = null;

    protected String userInfoUrl = null;

    protected String redirectUrlPrefix = null;

    public AbstractOauthSnsAuthService(
            String clientId,
            String clientSecret,
            String authUrl,
            String tokenUrl,
            String userInfoUrl,
            String redirectUrlPrefix) {
        this(clientId, clientSecret, authUrl, tokenUrl, userInfoUrl, redirectUrlPrefix, SnsAuthOptions.defaults());
    }

    /** 기존 생성자 계약을 유지하면서 양수 제한 시간을 가진 불변 통신 옵션을 주입한다. */
    public AbstractOauthSnsAuthService(
            String clientId,
            String clientSecret,
            String authUrl,
            String tokenUrl,
            String userInfoUrl,
            String redirectUrlPrefix,
            SnsAuthOptions snsAuthOptions) {
        this.snsAuthOptions = Objects.requireNonNull(snsAuthOptions, "snsAuthOptions");
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.authUrl = authUrl;
        this.tokenUrl = tokenUrl;
        this.userInfoUrl = userInfoUrl;
        this.redirectUrlPrefix = redirectUrlPrefix;
    }

    protected String getAuthUrl() {
        return this.authUrl;
    }

    protected String authorizationPrefix() {
        return getAuthUrl() + "?response_type=code&client_id=" + getClientId();
    }

    protected String redirectParameter() {
        return "&redirect_uri=" + UrlUtil.encode(getRedirectUri());
    }

    @Override
    public String getAuthUrl(String state, String nonce) {
        return authorizationPrefix() + "&state=" + state + redirectParameter();
    }

    @Override
    public String getClientId() {
        return this.clientId;
    }

    protected String getClientSecret() {
        return this.clientSecret;
    }

    protected String getTokenUrl() {
        return this.tokenUrl;
    }

    protected String getUserInfoUrl() {
        return this.userInfoUrl;
    }

    protected String getRedirectUri() {
        String prefix = this.redirectUrlPrefix.endsWith("/") ? this.redirectUrlPrefix : this.redirectUrlPrefix + "/";
        return prefix + getSnsSite();
    }

    /** 토큰 교환과 프로필 조회에 같은 유한 제한 시간을 적용하며 자동 재시도하지 않는다. */
    protected void configureHttpRequest(HTTPRequest httpRequest) {
        httpRequest.setConnectTimeout(snsAuthOptions.connectTimeoutMillis());
        httpRequest.setReadTimeout(snsAuthOptions.readTimeoutMillis());
    }

    protected URI getTokenEndpointURI() {

        return URI.create(getTokenUrl());
    }

    protected URI getUserInfoEndpointURI() {
        return URI.create(getUserInfoUrl());
    }

    protected URI getRedirectURI() {
        return URI.create(getRedirectUri());
    }

    protected ClientAuthentication getClientAuthentication() {

        return new ClientSecretBasic(new ClientID(getClientId()), new Secret(getClientSecret()));
    }

    /**
     * token 가져올때 요청 변수
     * @param code
     * @param state
     * @return
     */
    protected Map<String, String> getTokenParamMap(String code, String state) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("grant_type", "authorization_code");
        paramMap.put("client_id", getClientId());
        paramMap.put("client_secret", getClientSecret());
        // paramMap.put("code", code);
        paramMap.put("state", state);
        paramMap.put("redirect_uri", getRedirectUri());

        return paramMap;
    }

    protected String getScope() {
        return null;
    }

    /**
     * 기존 UserInfo 기반 확장점. 기본 구현은 공급자별 raw 변환으로 위임한다.
     * @param tokens
     * @param userInfo
     * @return
     */
    protected SnsUserInfo convertToUserInfo(Tokens tokens, UserInfo userInfo) {

        return convertProfileToUserInfo(tokens, userInfo.toJSONObject());
    }

    /**
     * 공급자 원본 JSON 검증·변환 확장점. 기본 구현은 문자열 sub 계약을 사용한다.
     * legacy 훅 호출은 공용 인증 경계에서 담당하므로 이 메서드에서 재호출하지 않는다.
     */
    protected SnsUserInfo convertProfileToUserInfo(Tokens tokens, Map<String, Object> profile) {
        Object subject = profile.get("sub");
        if (!(subject instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException("OAuth profile requires a string subject");
        }
        return new SnsUserInfo(
                getSnsSite(),
                tokens.toJSONObject(),
                text,
                optionalProfileText(profile.get("email")),
                optionalProfileText(profile.get("name")),
                profile);
    }

    /** 문자열 또는 정밀도를 보존한 정수만 공급자의 안정적 식별자로 허용한다. */
    protected String requireProfileId(Object value) {
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        if (value instanceof Byte
                || value instanceof Short
                || value instanceof Integer
                || value instanceof Long
                || value instanceof BigInteger) {
            return value.toString();
        }
        throw new IllegalArgumentException("OAuth profile requires a stable identifier");
    }

    /** 선택 프로필 값은 문자열일 때만 사용하며 누락이나 다른 타입은 null로 유지한다. */
    protected String optionalProfileText(Object value) {
        return value instanceof String text ? text : null;
    }

    /** 선택 중첩 객체가 없으면 빈 맵으로 취급한다. */
    protected Map<?, ?> optionalProfileObject(Object value) {
        return value instanceof Map<?, ?> object ? object : Map.of();
    }

    /** 최상위 id와 선택 이름·이메일을 사용하는 레거시 공급자 프로필을 변환한다. */
    protected SnsUserInfo convertIdProfile(Tokens tokens, Map<String, Object> profile) {
        return new SnsUserInfo(
                getSnsSite(),
                tokens.toJSONObject(),
                requireProfileId(profile.get("id")),
                optionalProfileText(profile.get("email")),
                optionalProfileText(profile.get("name")),
                profile);
    }

    /** 엄격한 JSON 객체 파싱으로 정수의 정밀도를 보존하고 원격 오류 본문을 노출하지 않는다. */
    private Map<String, Object> parseProfile(HTTPResponse response) {
        if (!response.indicatesSuccess()) {
            throw new IllegalArgumentException("OAuth profile HTTP request failed");
        }
        try {
            Object parsed = new JSONParser(JSONParser.MODE_STRICTEST | JSONParser.ACCEPT_TAILLING_SPACE)
                    .parse(response.getBody());
            if (!(parsed instanceof Map<?, ?> object)) {
                throw new IllegalArgumentException("OAuth profile must be an object");
            }
            Map<String, Object> profile = new HashMap<>();
            for (Map.Entry<?, ?> entry : object.entrySet()) {
                if (!(entry.getKey() instanceof String key)) {
                    throw new IllegalArgumentException("OAuth profile keys must be strings");
                }
                profile.put(key, entry.getValue());
            }
            if (profile.containsKey("error")) {
                throw new IllegalArgumentException("OAuth provider rejected the profile request");
            }
            return profile;
        } catch (net.minidev.json.parser.ParseException e) {
            // 파서 메시지는 공급자 응답 일부를 포함할 수 있어 원문을 연결하지 않는다.
            throw new IllegalArgumentException("Invalid OAuth profile JSON");
        }
    }

    protected TokenResponse tokenResponse(String code, String state) {
        try {
            AuthorizationCode authorizationCode = new AuthorizationCode(code);

            AuthorizationGrant codeGrant = new AuthorizationCodeGrant(authorizationCode, getRedirectURI());

            Scope scope = Scope.parse(getScope());
            TokenRequest.Builder tokenReqBuilder =
                    new TokenRequest.Builder(getTokenEndpointURI(), getClientAuthentication(), codeGrant).scope(scope);

            // 추가 파라미터
            Map<String, String> paramMap = getTokenParamMap(code, state);
            if (paramMap != null && !paramMap.isEmpty()) {
                paramMap.forEach((key, value) -> tokenReqBuilder.customParameter(key, new String[] {value}));
            }

            HTTPRequest httpRequest = tokenReqBuilder.build().toHTTPRequest();

            // 추가 header
            Map<String, String> headerMap = getTokenHeaderMap(code, state);
            if (headerMap != null && !headerMap.isEmpty()) {
                headerMap.forEach((key, value) -> httpRequest.setHeader(key, value));
            }

            configureHttpRequest(httpRequest);
            HTTPResponse httpResponse = httpRequest.send();
            if (!httpResponse.indicatesSuccess()) {
                throw new IllegalArgumentException("OAuth token HTTP request failed");
            }
            TokenResponse tokenResponse;
            try {
                tokenResponse = TokenResponse.parse(httpResponse);
            } catch (com.nimbusds.oauth2.sdk.ParseException e) {
                // Nimbus 파서 오류에 포함될 수 있는 응답 샘플을 외부 예외에 연결하지 않는다.
                throw new IllegalArgumentException("Invalid OAuth token response");
            }
            if (!tokenResponse.indicatesSuccess()) {
                throw new IllegalArgumentException("OAuth provider rejected the token request");
            }

            return tokenResponse;

        } catch (Exception e) {
            throw snsFailure("OAuth token exchange failed", e);
        }
    }

    /**
     * oauth2 방식으로 access_token을 이용해서 사용자 정보를 가져온다.
     * @param code
     * @param state
     * @return
     */
    protected SnsUserInfo snsUserInfoByOauth2(String code, String state) {

        try {

            TokenResponse tokenResponse = tokenResponse(code, state);

            Tokens tokens = tokenResponse.toSuccessResponse().getTokens();

            BearerAccessToken accessToken = tokens.getBearerAccessToken();

            UserInfoRequest userInfoRequest = new UserInfoRequest(getUserInfoEndpointURI(), accessToken);

            HTTPRequest httpRequest = userInfoRequest.toHTTPRequest();

            // 추가 header
            Map<String, String> headerMap = getUserInfoHeaderMap(code, state);
            if (headerMap != null && !headerMap.isEmpty()) {
                headerMap.forEach((key, value) -> httpRequest.setHeader(key, value));
            }

            configureHttpRequest(httpRequest);
            HTTPResponse httpResponse = httpRequest.send();

            Map<String, Object> profile = parseProfile(httpResponse);
            // legacy override 이전에도 공급자별 ID·성공 코드 검증을 완료해 sub 우회를 막는다.
            SnsUserInfo normalizedProfile = convertProfileToUserInfo(tokens, profile);
            Object subject = profile.get("sub");
            if (subject instanceof String text && !text.isBlank()) {
                return convertToUserInfo(tokens, new UserInfo(new JSONObject(profile)));
            }
            return normalizedProfile;

        } catch (Exception e) {

            throw snsFailure("OAuth profile retrieval failed", e);
        }
    }

    @Override
    public SnsUserInfo snsUserInfo(String code, String state, String nonce) {
        return snsUserInfoByOauth2(code, state);
    }
}
