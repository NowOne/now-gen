package com.nowone.cm.sns.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.util.JSONObjectUtils;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.oauth2.sdk.http.HTTPRequest;
import com.nimbusds.oauth2.sdk.http.HTTPResponse;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.sns.support.SnsTestServer;
import java.io.IOException;
import java.net.URI;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 실제 Nimbus/RSA 검증과 공개 시작·콜백 경계로 Microsoft의 단일 tenant 신뢰 사슬을 검증한다. */
class MicrosoftOidcInitializationTest {
    private static final String TENANT = "aaaabbbb-0000-cccc-1111-dddd2222eeee";
    private static final String OTHER_TENANT = "bbbbcccc-1111-dddd-2222-eeee3333ffff";
    private static final String PERSONAL_TENANT = "9188040d-6c67-4c5b-b112-36a304b66dad";
    private static final String TEMPLATE = "https://login.microsoftonline.com/{tenantid}/v2.0";
    private SnsTestServer snsTestServer;
    private RSAKey rsaKey;

    @BeforeEach
    void prepareLocalEndpoints() throws Exception {
        // Microsoft authority 요청의 실제 전송만 로컬로 연결하며 metadata/토큰 issuer 값은 실제 계약을 유지한다.
        snsTestServer = new SnsTestServer();
        rsaKey = new RSAKeyGenerator(2048).keyID("ms-fixture-key").generate();
    }

    @AfterEach
    void closeLocalEndpoints() {
        snsTestServer.close();
    }

    @Test
    void substitutesConfiguredGuidBeforeDiscoveryAndPreservesAuthorityTemplate() throws Exception {
        // 생성 중 common으로 치환한 URL이 남지 않고, 설정 GUID 경로를 최초 요청에서 사용해야 한다.
        FixtureService fixtureService = service(TEMPLATE, TENANT, null);
        discovery(fixtureService, issuer(TENANT));
        keyIssuer(TEMPLATE);
        token(TENANT, issuer(TENANT));
        assertNull(fixtureService.discoveryURI);
        assertTrue(fixtureService.getAuthUrl("fixture-state", "expected-nonce").contains("/auth?"));
        assertEquals(URI.create(issuer(TENANT) + "/.well-known/openid-configuration"), fixtureService.discoveryURI);
        assertEquals(TEMPLATE, fixtureService.configuredIssuerTemplate());
        assertEquals("member-1", callback(fixtureService).getSubject());
    }

    @Test
    void rejectsDefaultCommonWithoutExplicitValidationTenantBeforeNetwork() {
        // 기존 생성자는 보존하지만 common의 무제한 다중 tenant 수용을 기본값으로 활성화하지 않는다.
        FixtureService fixtureService = service(TEMPLATE, "common", null);
        assertThrows(CmException.class, () -> fixtureService.getAuthUrl("fixture-state", "expected-nonce"));
        assertNull(fixtureService.discoveryURI);
    }

    @Test
    void preservesExistingConstructorAndRejectsUnconfiguredCommon() {
        // 기존 public 생성자 그대로 조립해도 광범위 authority의 검증 tenant 누락은 네트워크 전에 거부한다.
        MsOIDCSnsAuthService msOIDCSnsAuthService =
                new MsOIDCSnsAuthService(
                        "test-client", "fixture-secret", "http://localhost/callback", "post", "common") {
                    @Override
                    protected HTTPResponse sendHttpRequest(HTTPRequest httpRequest) throws IOException {
                        return fail("검증 tenant 누락 상태에서 네트워크를 호출해서는 안 됩니다.");
                    }
                };
        assertThrows(CmException.class, () -> msOIDCSnsAuthService.getAuthUrl("fixture-state", "expected-nonce"));
    }

    @Test
    void acceptsCommonOnlyForExplicitSingleTenant() throws Exception {
        // tenant-independent discovery와 키 issuer의 템플릿을 모두 같은 설정 GUID로 결합한다.
        FixtureService fixtureService = service(TEMPLATE, "common", TENANT);
        discovery(fixtureService, TEMPLATE);
        keyIssuer(TEMPLATE);
        token(TENANT, issuer(TENANT));
        assertEquals("member-1", callback(fixtureService).getSubject());
        assertEquals(
                URI.create("https://login.microsoftonline.com/common/v2.0/.well-known/openid-configuration"),
                fixtureService.discoveryURI);
    }

    @Test
    void bindsDomainAuthorityToCanonicalGuidFromTrustedDiscovery() throws Exception {
        // 도메인 alias를 토큰에서 추론하지 않고 설정 authority의 discovery가 확정한 GUID에 고정한다.
        FixtureService fixtureService = service(TEMPLATE, "contoso.onmicrosoft.com", null);
        discovery(fixtureService, issuer(TENANT));
        keyIssuer(issuer(TENANT));
        token(TENANT, issuer(TENANT));
        assertEquals("member-1", callback(fixtureService).getSubject());
        assertEquals(
                URI.create(
                        "https://login.microsoftonline.com/contoso.onmicrosoft.com/v2.0/.well-known/openid-configuration"),
                fixtureService.discoveryURI);
    }

    @Test
    void rejectsDifferentSignedTidEvenWithTrustedIssuerAndSignature() throws Exception {
        // 서명과 issuer만 맞아도 다른 tenant의 tid를 가진 claim은 같은 연결 namespace로 들어올 수 없다.
        FixtureService fixtureService = trustedCommon();
        token(OTHER_TENANT, issuer(TENANT));
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsDifferentIssuerEvenWhenItHasGuidShape() throws Exception {
        // 정규식 형태 검사가 아니라 설정 tenant와 discovery issuer의 정확한 일치를 요구한다.
        FixtureService fixtureService = trustedCommon();
        token(OTHER_TENANT, issuer(OTHER_TENANT));
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsMissingTid() throws Exception {
        // OIDC 표준 claim을 모두 갖췄어도 Microsoft tenant 바인딩이 없으면 인증하지 않는다.
        FixtureService fixtureService = trustedCommon();
        token(null, issuer(TENANT));
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsNonGuidTid() throws Exception {
        // domain이나 common 문자열은 서명된 tid의 대체 값이 아니다.
        FixtureService fixtureService = trustedCommon();
        token("contoso.onmicrosoft.com", issuer(TENANT));
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsKeyRestrictedToAnotherIssuer() throws Exception {
        // 같은 kid/공개키로 서명이 맞더라도 JWK의 issuer 범위가 다른 tenant면 후보에서 제거한다.
        FixtureService fixtureService = trustedCommon();
        keyIssuer(issuer(OTHER_TENANT));
        token(TENANT, issuer(TENANT));
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsKeyWithoutIssuerRestriction() throws Exception {
        // custom issuer 속성을 Nimbus가 버리기 전에 누락을 검사하여 무제한 키로 해석하지 않는다.
        FixtureService fixtureService = trustedCommon();
        keyIssuer(null);
        token(TENANT, issuer(TENANT));
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsNonStringKeyIssuer() throws Exception {
        // issuer 속성이 객체/배열 등으로 변형되면 toString이나 임의 치환으로 키를 채택하지 않는다.
        FixtureService fixtureService = trustedCommon();
        Map<String, Object> publicKey = rsaKey.toPublicJWK().toJSONObject();
        publicKey.put("issuer", Map.of("value", issuer(TENANT)));
        snsTestServer.respond("/jwks", JSONObjectUtils.toJSONString(Map.of("keys", List.of(publicKey))));
        token(TENANT, issuer(TENANT));
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsUnrecognizedKeyIssuerTemplate() throws Exception {
        // 정확히 승인된 Microsoft 템플릿만 지원하며 임의 대소문자/다른 placeholder는 허용하지 않는다.
        FixtureService fixtureService = trustedCommon();
        keyIssuer("https://login.microsoftonline.com/{tenantId}/v2.0");
        token(TENANT, issuer(TENANT));
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsInvalidJwksJson() throws Exception {
        // 파싱 오류를 빈 성공이나 서명 검증 생략으로 바꾸지 않는다.
        FixtureService fixtureService = trustedCommon();
        snsTestServer.respond("/jwks", "not-json");
        token(TENANT, issuer(TENANT));
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsTokenAlgorithmOutsideMetadataAndTrustedConfiguration() throws Exception {
        // tid/issuer 관계가 맞아도 metadata와 신뢰 설정의 교집합 밖 알고리즘은 거부한다.
        FixtureService fixtureService = trustedCommon();
        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS384)
                        .keyID("ms-fixture-key")
                        .build(),
                claims(TENANT, issuer(TENANT)));
        signedJWT.sign(new RSASSASigner(rsaKey));
        respondToken(signedJWT.serialize());
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsInvalidSignatureDespiteMatchingTenantAndKeyIssuer() throws Exception {
        // issuer/tid/JWK issuer 관계가 모두 맞아도 실제 서명 검증을 대체하지 않는다.
        FixtureService fixtureService = trustedCommon();
        rsaKey = new RSAKeyGenerator(2048).keyID("ms-fixture-key").generate();
        token(TENANT, issuer(TENANT));
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsDiscoveryIssuerOutsideConfiguredTenant() {
        // 신뢰 URL에서 받은 metadata라도 설정 GUID와 다른 issuer를 광고하면 검증기로 게시하지 않는다.
        FixtureService fixtureService = service(TEMPLATE, TENANT, null);
        discovery(fixtureService, issuer(OTHER_TENANT));
        assertThrows(CmException.class, () -> fixtureService.getAuthUrl("fixture-state", "expected-nonce"));
    }

    @Test
    void acceptsConsumersOnlyForKnownPersonalTenant() throws Exception {
        // consumers alias는 개인 계정 tenant 하나에만 바인딩된다.
        FixtureService fixtureService = service(TEMPLATE, "consumers", PERSONAL_TENANT);
        discovery(fixtureService, issuer(PERSONAL_TENANT));
        keyIssuer(issuer(PERSONAL_TENANT));
        token(PERSONAL_TENANT, issuer(PERSONAL_TENANT));
        assertEquals("member-1", callback(fixtureService).getSubject());
    }

    @Test
    void rejectsConsumersWithOrganizationalValidationTenantBeforeNetwork() {
        // consumers에 조직 tenant를 섞은 잘못된 조립은 원격 조회 전에 거부한다.
        FixtureService fixtureService = service(TEMPLATE, "consumers", TENANT);
        assertThrows(CmException.class, () -> fixtureService.getAuthUrl("fixture-state", "expected-nonce"));
        assertNull(fixtureService.discoveryURI);
    }

    @Test
    void rejectsOrganizationsWithPersonalValidationTenantBeforeNetwork() {
        // organizations alias에서 개인 계정 tenant를 허용하지 않는다.
        FixtureService fixtureService = service(TEMPLATE, "organizations", PERSONAL_TENANT);
        assertThrows(CmException.class, () -> fixtureService.getAuthUrl("fixture-state", "expected-nonce"));
        assertNull(fixtureService.discoveryURI);
    }

    @Test
    void acceptsOrganizationsWithOneOrganizationalTenant() throws Exception {
        // organizations 역시 무제한 다중 tenant가 아니라 설정한 조직 tenant 하나만 검증한다.
        FixtureService fixtureService = service(TEMPLATE, "organizations", TENANT);
        discovery(fixtureService, TEMPLATE);
        keyIssuer(TEMPLATE);
        token(TENANT, issuer(TENANT));
        assertEquals("member-1", callback(fixtureService).getSubject());
    }

    @Test
    void keepsCustomIssuerExactInsteadOfApplyingMicrosoftUrlPattern() throws Exception {
        // 기존 사용자 정의 issuer는 신뢰 설정의 정확한 URI에만 바인딩한다.
        String customIssuer = snsTestServer.issuer() + "/custom";
        FixtureService fixtureService = service(customIssuer, TENANT, null);
        discovery(fixtureService, customIssuer);
        keyIssuer(customIssuer);
        token(TENANT, customIssuer);
        assertEquals("member-1", callback(fixtureService).getSubject());
    }

    @Test
    void rejectsCustomIssuerMismatch() throws Exception {
        // custom issuer 설정이 있다고 token issuer나 discovery를 임의로 허용하지 않는다.
        String customIssuer = snsTestServer.issuer() + "/custom";
        FixtureService fixtureService = service(customIssuer, TENANT, null);
        discovery(fixtureService, customIssuer);
        keyIssuer(customIssuer);
        token(TENANT, customIssuer + "/other");
        assertThrows(CmException.class, () -> callback(fixtureService));
    }

    @Test
    void rejectsCustomDiscoveryMismatch() {
        // 사용자 정의 authority에서도 metadata issuer exact 비교가 생략되지 않는다.
        String customIssuer = snsTestServer.issuer() + "/custom";
        FixtureService fixtureService = service(customIssuer, TENANT, null);
        discovery(fixtureService, customIssuer + "/other");
        assertThrows(CmException.class, () -> fixtureService.getAuthUrl("fixture-state", "expected-nonce"));
    }

    @Test
    void ignoresTokenJkuForKeySourceSelection() throws Exception {
        // header jku의 응답을 조회하지 않고 신뢰 metadata의 JWKS로 서명만 확인한다.
        FixtureService fixtureService = trustedCommon();
        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256)
                        .keyID("ms-fixture-key")
                        .jwkURL(URI.create(snsTestServer.issuer() + "/untrusted-jwks"))
                        .build(),
                claims(TENANT, issuer(TENANT)));
        signedJWT.sign(new RSASSASigner(rsaKey));
        respondToken(signedJWT.serialize());
        assertEquals("member-1", callback(fixtureService).getSubject());
    }

    private FixtureService trustedCommon() {
        FixtureService fixtureService = service(TEMPLATE, "common", TENANT);
        discovery(fixtureService, TEMPLATE);
        keyIssuer(TEMPLATE);
        return fixtureService;
    }

    private FixtureService service(String issuerUrl, String authorityTenant, String validationTenant) {
        return new FixtureService(issuerUrl, authorityTenant, validationTenant, snsTestServer);
    }

    private void discovery(FixtureService fixtureService, String metadataIssuer) {
        String base = snsTestServer.issuer();
        String path =
                URI.create(fixtureService.resolvedDiscoveryIssuer()).getPath() + "/.well-known/openid-configuration";
        snsTestServer.respond(path, """
                {"issuer":"%s","authorization_endpoint":"%s/auth","token_endpoint":"%s/token",
                "jwks_uri":"%s/jwks","response_types_supported":["code"],"subject_types_supported":["public"],
                "id_token_signing_alg_values_supported":["RS256"]}
                """.formatted(metadataIssuer, base, base, base));
    }

    private void keyIssuer(String issuer) {
        Map<String, Object> publicKey = rsaKey.toPublicJWK().toJSONObject();
        if (issuer != null) {
            publicKey.put("issuer", issuer);
        }
        snsTestServer.respond("/jwks", JSONObjectUtils.toJSONString(Map.of("keys", List.of(publicKey))));
    }

    private static String issuer(String tenant) {
        return "https://login.microsoftonline.com/" + tenant + "/v2.0";
    }

    private JWTClaimsSet claims(String tenant, String issuer) {
        return new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject("member-1")
                .audience("test-client")
                .issueTime(new Date())
                .expirationTime(new Date(System.currentTimeMillis() + 300000))
                .claim("nonce", "expected-nonce")
                .claim("tid", tenant)
                .build();
    }

    private void token(String tenant, String issuer) throws Exception {
        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256)
                        .keyID("ms-fixture-key")
                        .build(),
                claims(tenant, issuer));
        signedJWT.sign(new RSASSASigner(rsaKey));
        respondToken(signedJWT.serialize());
    }

    private void respondToken(String token) {
        snsTestServer.respond("/token", """
                {"access_token":"fixture-access","token_type":"Bearer","id_token":"%s"}
                """.formatted(token));
    }

    private SnsUserInfo callback(FixtureService fixtureService) {
        return fixtureService.snsUserInfo("fixture-code", "fixture-state", "expected-nonce");
    }

    private static final class FixtureService extends MsOIDCSnsAuthService {
        private final SnsTestServer snsTestServer;
        private URI discoveryURI;

        private FixtureService(
                String issuerUrl, String authorityTenant, String validationTenant, SnsTestServer snsTestServer) {
            super(
                    "test-client",
                    "fixture-secret",
                    issuerUrl,
                    "openid",
                    "http://localhost/callback",
                    7,
                    "post",
                    authorityTenant,
                    validationTenant,
                    SnsAuthOptions.defaults());
            this.snsTestServer = snsTestServer;
        }

        private String configuredIssuerTemplate() {
            return issuerUrl;
        }

        private String resolvedDiscoveryIssuer() {
            return getIssuerUrl();
        }

        @Override
        protected HTTPResponse sendHttpRequest(HTTPRequest httpRequest) throws IOException {
            if (httpRequest.getURI().getPath().endsWith("/.well-known/openid-configuration")) {
                discoveryURI = httpRequest.getURI();
                HTTPRequest localRequest = new HTTPRequest(
                        httpRequest.getMethod(), URI.create(snsTestServer.issuer() + discoveryURI.getRawPath()));
                localRequest.setConnectTimeout(httpRequest.getConnectTimeout());
                localRequest.setReadTimeout(httpRequest.getReadTimeout());
                return localRequest.send();
            }
            return super.sendHttpRequest(httpRequest);
        }
    }
}
