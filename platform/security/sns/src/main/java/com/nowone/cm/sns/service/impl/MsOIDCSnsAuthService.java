package com.nowone.cm.sns.service.impl;

import com.nimbusds.jose.util.JSONObjectUtils;
import com.nimbusds.jose.util.Resource;
import com.nimbusds.jose.util.ResourceRetriever;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.oauth2.sdk.auth.ClientAuthentication;
import com.nimbusds.oauth2.sdk.auth.ClientSecretBasic;
import com.nimbusds.oauth2.sdk.auth.ClientSecretPost;
import com.nimbusds.oauth2.sdk.http.HTTPRequest;
import com.nimbusds.oauth2.sdk.http.HTTPResponse;
import com.nimbusds.oauth2.sdk.id.Issuer;
import com.nimbusds.openid.connect.sdk.op.OIDCProviderConfigurationRequest;
import com.nimbusds.openid.connect.sdk.op.OIDCProviderMetadata;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.abst.AbstractOIDCSnsAuthService;
import java.io.IOException;
import java.net.URI;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minidev.json.JSONObject;

public class MsOIDCSnsAuthService extends AbstractOIDCSnsAuthService {

    private static final String MICROSOFT_ISSUER_PREFIX = "https://login.microsoftonline.com/";
    private static final String MICROSOFT_ISSUER_TEMPLATE = MICROSOFT_ISSUER_PREFIX + "{tenantid}/v2.0";
    private static final String PERSONAL_TENANT = "9188040d-6c67-4c5b-b112-36a304b66dad";

    private final String msClientSend;
    private final String tenantId;
    private final String validationTenantId;

    // 최초 신뢰 discovery에 바인딩한 tenant는 refresh로 바꾸지 않는다. 기존 site/sub 연결 키를 보호한다.
    private String resolvedValidationTenantId;
    private Issuer validationIssuer;

    public MsOIDCSnsAuthService(
            String clientId, String clientSecret, String redirectUrlPrefix, String msClientSend, String tenantId) {
        this(
                clientId,
                clientSecret,
                "https://login.microsoftonline.com/{tenantid}/v2.0",
                "openid email profile",
                redirectUrlPrefix,
                msClientSend,
                tenantId);
    }

    public MsOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            String msClientSend,
            String tenantId) {
        this(clientId, clientSecret, issurUrl, scope, redirectUrlPrefix, 7, msClientSend, tenantId);
    }

    public MsOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            int refreshTime,
            String msClientSend,
            String tenantId) {
        this(
                clientId,
                clientSecret,
                issurUrl,
                scope,
                redirectUrlPrefix,
                refreshTime,
                msClientSend,
                tenantId,
                SnsAuthOptions.defaults());
    }

    /** tenant 필드를 모두 설정한 뒤 최초 요청에서 초기화하며 선택 설정을 부모에게 위임한다. */
    public MsOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            int refreshTime,
            String msClientSend,
            String tenantId,
            SnsAuthOptions snsAuthOptions) {
        this(
                clientId,
                clientSecret,
                issurUrl,
                scope,
                redirectUrlPrefix,
                refreshTime,
                msClientSend,
                tenantId,
                null,
                snsAuthOptions);
    }

    /**
     * tenant-independent authority도 하나의 명시적 GUID tenant만 검증하도록 제한한다.
     * 기존 생성자는 유지하며 common/organizations/consumers의 검증 GUID 누락은 최초 요청에서 거부한다.
     */
    public MsOIDCSnsAuthService(
            String clientId,
            String clientSecret,
            String issurUrl,
            String scope,
            String redirectUrlPrefix,
            int refreshTime,
            String msClientSend,
            String tenantId,
            String validationTenantId,
            SnsAuthOptions snsAuthOptions) {
        super(clientId, clientSecret, issurUrl, scope, redirectUrlPrefix, refreshTime, snsAuthOptions);
        this.msClientSend = msClientSend;
        this.tenantId = tenantId == null || tenantId.isBlank() ? "common" : tenantId.toLowerCase(Locale.ROOT);
        this.validationTenantId = validationTenantId;
    }

    @Override
    public String getSnsSite() {
        return "ms";
    }

    protected String getMsClientSend() {

        return this.msClientSend;
    }

    protected String getTenantId() {
        return this.tenantId;
    }

    @Override
    protected String getIssuerUrl() {
        // 원래 issuerUrl 템플릿은 보존하고 모든 하위 필드가 설정된 뒤 신뢰 authority를 계산한다.
        return issuerUrl.replace("{tenantid}", getTenantId());
    }

    @Override
    protected synchronized void init() {

        if (isValidConfig()) {
            return;
        }

        try {
            // authority/검증 tenant 정책은 원격 요청 이전에 확정한다. 토큰 값을 주소 선택에 사용하지 않는다.
            boolean microsoftAuthority = isMicrosoftAuthority();
            String configuredTenant = configuredValidationTenant(microsoftAuthority);
            Issuer issuer = new Issuer(getIssuerUrl());
            OIDCProviderConfigurationRequest request = new OIDCProviderConfigurationRequest(issuer);
            HTTPRequest httpRequest = request.toHTTPRequest();
            httpRequest.setConnectTimeout(snsAuthOptions.connectTimeoutMillis());
            httpRequest.setReadTimeout(snsAuthOptions.readTimeoutMillis());
            HTTPResponse httpResponse = sendHttpRequest(httpRequest);
            httpResponse.ensureStatusCode(HTTPResponse.SC_OK);
            JSONObject jsonObject = httpResponse.getBodyAsJSONObject();
            Object advertisedIssuer = jsonObject.get("issuer");
            if (!(advertisedIssuer instanceof String metadataIssuer)) {
                throw new CmException(CmErrorCode.SNS_FAILED);
            }
            String resolvedTenant = configuredTenant;
            String expectedIssuer;
            if (microsoftAuthority) {
                if (MICROSOFT_ISSUER_TEMPLATE.equals(metadataIssuer)) {
                    if (resolvedTenant == null) {
                        throw new CmException(CmErrorCode.SNS_FAILED);
                    }
                    metadataIssuer = microsoftIssuer(resolvedTenant);
                }
                String metadataTenant = tenantFromMicrosoftIssuer(metadataIssuer);
                if (resolvedTenant == null) {
                    resolvedTenant = metadataTenant;
                }
                if (!resolvedTenant.equals(metadataTenant)) {
                    throw new CmException(CmErrorCode.SNS_FAILED);
                }
                expectedIssuer = microsoftIssuer(resolvedTenant);
            } else {
                expectedIssuer = getIssuerUrl();
                if (!expectedIssuer.equals(metadataIssuer) || resolvedTenant == null) {
                    throw new CmException(CmErrorCode.SNS_FAILED);
                }
            }
            enforceAuthorityAccountType(resolvedTenant);
            if (resolvedValidationTenantId != null && !resolvedValidationTenantId.equals(resolvedTenant)) {
                throw new CmException(CmErrorCode.SNS_FAILED);
            }
            jsonObject.put("issuer", expectedIssuer);
            OIDCProviderMetadata metadata = OIDCProviderMetadata.parse(jsonObject);
            this.validationIssuer = new Issuer(expectedIssuer);
            this.resolvedValidationTenantId = resolvedTenant;
            this.opMetadata = metadata;
            cacheTime = System.currentTimeMillis();
        } catch (CmException e) {
            throw e;
        } catch (Exception e) {
            throw snsFailure("ms-oidc-discovery", e);
        }
    }

    private boolean isMicrosoftAuthority() {
        URI authority = URI.create(getIssuerUrl());
        if (!"login.microsoftonline.com".equalsIgnoreCase(authority.getHost())) {
            return false;
        }
        if (!"https".equals(authority.getScheme())
                || authority.getPort() != -1
                || authority.getUserInfo() != null
                || authority.getQuery() != null
                || authority.getFragment() != null
                || !("/" + tenantId + "/v2.0").equals(authority.getPath())) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        }
        return true;
    }

    private String configuredValidationTenant(boolean microsoftAuthority) {
        if (!tenantId.matches("[a-z0-9](?:[a-z0-9.-]*[a-z0-9])?")) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        }
        String configuredTenant = validationTenantId == null ? null : requireGuid(validationTenantId);
        if (isGuid(tenantId)) {
            String authorityTenant = requireGuid(tenantId);
            if (configuredTenant != null && !configuredTenant.equals(authorityTenant)) {
                throw new CmException(CmErrorCode.SNS_FAILED);
            }
            configuredTenant = authorityTenant;
        } else if (isTenantIndependentAuthority() && configuredTenant == null) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        } else if (!microsoftAuthority && configuredTenant == null) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        }
        if (configuredTenant != null) {
            enforceAuthorityAccountType(configuredTenant);
        }
        return configuredTenant;
    }

    private boolean isTenantIndependentAuthority() {
        return "common".equals(tenantId) || "organizations".equals(tenantId) || "consumers".equals(tenantId);
    }

    private void enforceAuthorityAccountType(String tenant) {
        if (("consumers".equals(tenantId) && !PERSONAL_TENANT.equals(tenant))
                || ("organizations".equals(tenantId) && PERSONAL_TENANT.equals(tenant))) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        }
    }

    private static boolean isGuid(String value) {
        return value != null
                && value.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    }

    private static String requireGuid(String value) {
        if (!isGuid(value)) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        }
        return UUID.fromString(value).toString();
    }

    private static String microsoftIssuer(String tenant) {
        return MICROSOFT_ISSUER_PREFIX + tenant + "/v2.0";
    }

    private static String tenantFromMicrosoftIssuer(String issuer) {
        if (!issuer.startsWith(MICROSOFT_ISSUER_PREFIX) || !issuer.endsWith("/v2.0")) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        }
        String tenant = issuer.substring(MICROSOFT_ISSUER_PREFIX.length(), issuer.length() - "/v2.0".length());
        String canonicalTenant = requireGuid(tenant);
        if (!microsoftIssuer(canonicalTenant).equals(issuer)) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        }
        return canonicalTenant;
    }

    @Override
    protected synchronized Issuer getValidationIssuer(OIDCProviderMetadata metadata) {
        if (validationIssuer == null || !validationIssuer.equals(metadata.getIssuer())) {
            throw new CmException(CmErrorCode.SNS_FAILED);
        }
        return validationIssuer;
    }

    @Override
    protected synchronized void validateVerifiedClaims(JWTClaimsSet claimsSet) {
        try {
            String tid = claimsSet.getStringClaim("tid");
            String expectedIssuer = getRequestValidationIssuer().getValue();
            if (!requireGuid(tid).equals(resolvedValidationTenantId)
                    || !expectedIssuer.equals(claimsSet.getIssuer())
                    || (expectedIssuer.startsWith(MICROSOFT_ISSUER_PREFIX)
                            && !microsoftIssuer(tid).equals(claimsSet.getIssuer()))) {
                throw new CmException(CmErrorCode.SNS_FAILED);
            }
        } catch (ParseException e) {
            throw snsFailure("ms-oidc-claims", e);
        }
    }

    @Override
    protected synchronized ResourceRetriever getJwkResourceRetriever(Issuer expectedIssuer) {
        ResourceRetriever resourceRetriever = super.getJwkResourceRetriever(expectedIssuer);
        String expectedIssuerValue = expectedIssuer.getValue();
        String expectedTenant = resolvedValidationTenantId;
        boolean microsoftAuthority = isMicrosoftAuthority();
        return url -> {
            Resource resource = resourceRetriever.retrieveResource(url);
            try {
                Map<String, Object> jwks = JSONObjectUtils.parse(resource.getContent());
                List<Object> keys = JSONObjectUtils.getJSONArray(jwks, "keys");
                if (keys == null) {
                    throw new IOException("SNS JWKS 형식이 올바르지 않습니다.");
                }
                List<Object> eligibleKeys = new ArrayList<>();
                for (Object key : keys) {
                    if (!(key instanceof Map<?, ?> keyObject)
                            || !(keyObject.get("issuer") instanceof String keyIssuer)) {
                        continue;
                    }
                    String resolvedIssuer = microsoftAuthority && MICROSOFT_ISSUER_TEMPLATE.equals(keyIssuer)
                            ? microsoftIssuer(expectedTenant)
                            : keyIssuer;
                    if (expectedIssuerValue.equals(resolvedIssuer)) {
                        eligibleKeys.add(keyObject);
                    }
                }
                if (eligibleKeys.isEmpty()) {
                    throw new IOException("SNS 검증 범위에 맞는 서명 키가 없습니다.");
                }
                // Nimbus가 JWK custom issuer 속성을 버리기 전에 제한한다. RemoteJWKSet TTL/회전은 그대로 유지한다.
                jwks.put("keys", eligibleKeys);
                return new Resource(JSONObjectUtils.toJSONString(jwks), resource.getContentType());
            } catch (ParseException e) {
                throw new IOException("SNS JWKS 형식이 올바르지 않습니다.", e);
            }
        };
    }

    @Override
    protected ClientAuthentication getClientAuthentication() {
        if (this.clientAuthentication == null) {

            if (getMsClientSend().equals("post")) {
                this.clientAuthentication = new ClientSecretPost(getOidcClient(), getOidcSecret());
                return this.clientAuthentication;
            }

            this.clientAuthentication = new ClientSecretBasic(getOidcClient(), getOidcSecret());
        }

        return this.clientAuthentication;
    }
}
