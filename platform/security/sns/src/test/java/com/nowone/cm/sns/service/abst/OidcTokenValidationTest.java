package com.nowone.cm.sns.service.abst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nimbusds.jose.EncryptionMethod;
import com.nimbusds.jose.JWEAlgorithm;
import com.nimbusds.jose.JWEHeader;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.DirectEncrypter;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.EncryptedJWT;
import com.nimbusds.jwt.JWT;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.sns.support.SnsTestServer;
import java.util.Date;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 공개 인증 경계와 실제 Nimbus 서명을 사용한다. 실계정·외부 네트워크·private reflection은 사용하지 않는다. */
class OidcTokenValidationTest {
    private SnsTestServer snsTestServer;
    private RSAKey rsaKey;
    private FixtureService fixtureService;

    @BeforeEach
    void prepareTrustedProvider() throws Exception {
        // 테스트마다 독립 포트와 새 RSA 키를 사용하여 전역 상태나 다른 공급자 캐시에 의존하지 않는다.
        snsTestServer = new SnsTestServer();
        rsaKey = new RSAKeyGenerator(2048).keyID("fixture-key").generate();
        discovery(true, "\"RS256\",\"PS256\"");
        snsTestServer.respond("/jwks", new JWKSet(rsaKey.toPublicJWK()).toString());
        fixtureService = new FixtureService(snsTestServer.issuer(), SnsAuthOptions.defaults());
    }

    @AfterEach
    void stopLocalProvider() {
        snsTestServer.close();
    }

    @Test
    void acceptsValidSignedTokenAndExposesVerifiedProfile() throws Exception {
        // 공개 시작/콜백 양쪽을 호출한다. nonce와 서명 검증을 모두 통과한 claim만 프로필에 나타나야 한다.
        String url = fixtureService.getAuthUrl("fixture-state", "expected-nonce");
        assertTrue(url.startsWith(snsTestServer.issuer() + "/auth?"));
        token(signed(claims().build(), rsaKey, JWSAlgorithm.RS256));
        SnsUserInfo snsUserInfo = callback("expected-nonce");
        assertEquals("member-1", snsUserInfo.getSubject());
        assertEquals("Member", snsUserInfo.getName());
        assertEquals("member@example.test", snsUserInfo.getEmail());
    }

    @Test
    void rejectsUnsignedToken() throws Exception {
        // 유효한 claim을 복사했어도 PlainJWT의 alg=none은 인증 수단이 아니다.
        token(new PlainJWT(claims().build()).serialize());
        assertRejected("expected-nonce");
    }

    @Test
    void rejectsEncryptedToken() throws Exception {
        // 암호화는 신뢰 서명의 대체물이 아니다. 지원하지 않는 JWE 형태는 claim 변환 전에 거부한다.
        EncryptedJWT encryptedJWT =
                new EncryptedJWT(new JWEHeader(JWEAlgorithm.DIR, EncryptionMethod.A256GCM), claims().build());
        encryptedJWT.encrypt(new DirectEncrypter(new byte[32]));
        token(encryptedJWT.serialize());
        assertRejected("expected-nonce");
    }

    @Test
    void acceptsExplicitlyConfiguredEs256() throws Exception {
        // EC 알고리즘도 토큰 헤더가 아니라 명시적 신뢰 설정과 discovery의 교집합에서 허용된다.
        ECKey ecKey = new ECKeyGenerator(Curve.P_256).keyID("fixture-key").generate();
        discovery(true, "\"RS256\",\"ES256\"");
        snsTestServer.respond("/jwks", new JWKSet(ecKey.toPublicJWK()).toString());
        fixtureService = new FixtureService(
                snsTestServer.issuer(), new SnsAuthOptions(3000, 5000, Set.of(JWSAlgorithm.RS256, JWSAlgorithm.ES256)));
        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.ES256).keyID("fixture-key").build(), claims().build());
        signedJWT.sign(new ECDSASigner(ecKey));
        token(signedJWT.serialize());
        assertEquals("member-1", callback("expected-nonce").getSubject());
    }

    @Test
    void rejectsInvalidSignature() throws Exception {
        // 같은 kid를 가장한 다른 개인키로 서명해도 메타데이터의 JWKS만 신뢰해야 한다.
        RSAKey attackerKey = new RSAKeyGenerator(2048).keyID("fixture-key").generate();
        token(signed(claims().build(), attackerKey, JWSAlgorithm.RS256));
        assertRejected("expected-nonce");
    }

    @Test
    void rejectsAlgorithmNotInTrustedConfiguration() throws Exception {
        // 공급자가 PS256을 광고하더라도 기본 신뢰 목록 RS256을 토큰 헤더가 확대할 수 없다.
        token(signed(claims().build(), rsaKey, JWSAlgorithm.PS256));
        assertRejected("expected-nonce");
    }

    @Test
    void acceptsExplicitlyConfiguredPs256() throws Exception {
        // 추가 알고리즘은 신뢰 설정과 공급자 메타데이터 양쪽이 허용해야 한다.
        fixtureService = new FixtureService(
                snsTestServer.issuer(), new SnsAuthOptions(3000, 5000, Set.of(JWSAlgorithm.RS256, JWSAlgorithm.PS256)));
        token(signed(claims().build(), rsaKey, JWSAlgorithm.PS256));
        assertEquals("member-1", callback("expected-nonce").getSubject());
    }

    @Test
    void rejectsAlgorithmAbsentFromMetadata() throws Exception {
        // 로컬 설정에 있어도 메타데이터에 없는 알고리즘으로는 검증기를 구성하지 않는다.
        discovery(true, "\"RS256\"");
        fixtureService =
                new FixtureService(snsTestServer.issuer(), new SnsAuthOptions(3000, 5000, Set.of(JWSAlgorithm.PS256)));
        token(signed(claims().build(), rsaKey, JWSAlgorithm.PS256));
        assertRejected("expected-nonce");
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        // 서명이 정확해도 이미 만료된 토큰은 거부한다.
        token(signed(
                claims().expirationTime(new Date(System.currentTimeMillis() - 300000))
                        .build(),
                rsaKey,
                JWSAlgorithm.RS256));
        assertRejected("expected-nonce");
    }

    @Test
    void rejectsMissingExpiration() throws Exception {
        // exp가 누락된 경우에도 무기한 유효한 토큰으로 취급하지 않는다.
        token(signed(claims().expirationTime(null).build(), rsaKey, JWSAlgorithm.RS256));
        assertRejected("expected-nonce");
    }

    @Test
    void rejectsWrongIssuer() throws Exception {
        // 토큰의 issuer는 조회 주소로 쓰지 않고 신뢰 discovery issuer와 정확히 비교한다.
        token(signed(claims().issuer("https://untrusted.example.test").build(), rsaKey, JWSAlgorithm.RS256));
        assertRejected("expected-nonce");
    }

    @Test
    void rejectsWrongAudience() throws Exception {
        // 다른 클라이언트에게 발급된 유효 서명 토큰도 재사용할 수 없다.
        token(signed(claims().audience("another-client").build(), rsaKey, JWSAlgorithm.RS256));
        assertRejected("expected-nonce");
    }

    @Test
    void rejectsMissingExpectedNonce() throws Exception {
        // 소비자가 nonce를 잃어버렸을 때 선택 검증으로 후퇴하지 않는다.
        token(signed(claims().build(), rsaKey, JWSAlgorithm.RS256));
        assertRejected(null);
    }

    @Test
    void rejectsMissingTokenNonce() throws Exception {
        // 서버 측 nonce가 있더라도 토큰 claim 자체가 없으면 요청에 바인딩할 수 없다.
        token(signed(claims().claim("nonce", null).build(), rsaKey, JWSAlgorithm.RS256));
        assertRejected("expected-nonce");
    }

    @Test
    void rejectsWrongTokenNonce() throws Exception {
        // 서명된 다른 로그인 흐름의 토큰은 현재 흐름을 인증할 수 없다.
        token(signed(claims().claim("nonce", "other-nonce").build(), rsaKey, JWSAlgorithm.RS256));
        CmException failure = assertThrows(CmException.class, () -> callback("expected-nonce"));
        assertEquals(400, failure.getStatusCode());
    }

    @Test
    void rejectsMissingJwks() throws Exception {
        // JWKS가 없다는 이유로 서명 검증을 생략하는 성공 경로가 없어야 한다.
        discovery(false, "\"RS256\"");
        token(signed(claims().build(), rsaKey, JWSAlgorithm.RS256));
        assertRejected("expected-nonce");
    }

    @Test
    void rejectsBlankSubject() throws Exception {
        // 공급자 연결 키가 될 sub는 공백이 아닌 식별자여야 한다.
        token(signed(claims().subject("  ").build(), rsaKey, JWSAlgorithm.RS256));
        assertRejected("expected-nonce");
    }

    @Test
    void rejectsUnavailableDiscovery() throws Exception {
        // discovery 실패를 빈 설정/성공 프로필로 대체하지 않는다.
        snsTestServer.respond("/.well-known/openid-configuration", "{}");
        assertThrows(CmException.class, () -> fixtureService.getAuthUrl("fixture-state", "expected-nonce"));
    }

    @Test
    void initializesOnlyAfterSubclassConfiguration() {
        // 생성 중 가상 init 호출이 없어야 아래 생성자에서 설정한 필드를 최초 요청이 볼 수 있다.
        assertEquals(0, fixtureService.initializations);
        fixtureService.getAuthUrl("fixture-state", "expected-nonce");
        assertEquals("configured", fixtureService.observedConfiguration);
    }

    @Test
    void rejectsUnsafeOptions() {
        // 무제한/음수 제한 시간과 HMAC/none 계열을 설정 단계에서 거부한다.
        assertThrows(IllegalArgumentException.class, () -> new SnsAuthOptions(0, 5000, Set.of(JWSAlgorithm.RS256)));
        assertThrows(IllegalArgumentException.class, () -> new SnsAuthOptions(3000, -1, Set.of(JWSAlgorithm.RS256)));
        assertThrows(IllegalArgumentException.class, () -> new SnsAuthOptions(3000, 5000, Set.of(JWSAlgorithm.HS256)));
        assertEquals(3000, SnsAuthOptions.defaults().connectTimeoutMillis());
        assertEquals(5000, SnsAuthOptions.defaults().readTimeoutMillis());
    }

    private JWTClaimsSet.Builder claims() {
        return new JWTClaimsSet.Builder()
                .issuer(snsTestServer.issuer())
                .subject("member-1")
                .audience("test-client")
                .issueTime(new Date())
                .expirationTime(new Date(System.currentTimeMillis() + 300000))
                .claim("nonce", "expected-nonce")
                .claim("name", "Member")
                .claim("email", "member@example.test");
    }

    private String signed(JWTClaimsSet claims, RSAKey key, JWSAlgorithm algorithm) throws Exception {
        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader.Builder(algorithm).keyID("fixture-key").build(), claims);
        signedJWT.sign(new RSASSASigner(key));
        return signedJWT.serialize();
    }

    private void discovery(boolean withJwks, String algorithms) {
        String issuer = snsTestServer.issuer();
        snsTestServer.respond("/.well-known/openid-configuration", """
                {"issuer":"%s","authorization_endpoint":"%s/auth","token_endpoint":"%s/token",
                %s "response_types_supported":["code"],"subject_types_supported":["public"],
                "id_token_signing_alg_values_supported":[%s]}
                """.formatted(
                        issuer, issuer, issuer, withJwks ? "\"jwks_uri\":\"" + issuer + "/jwks\"," : "", algorithms));
    }

    private void token(String token) {
        snsTestServer.respond("/token", """
                {"access_token":"fixture-access","token_type":"Bearer","id_token":"%s"}
                """.formatted(token));
    }

    private SnsUserInfo callback(String nonce) {
        return fixtureService.snsUserInfo("fixture-code", "fixture-state", nonce);
    }

    private void assertRejected(String nonce) {
        assertThrows(CmException.class, () -> callback(nonce));
    }

    @Test
    void appliesStricterLegacyValidationHookAfterMandatoryValidation() throws Exception {
        // 기존 확장 구현의 추가 거부 정책은 기본 검증에 성공한 토큰에도 계속 적용되어야 한다.
        CmException policyRejection = new CmException(CmErrorCode.SNS_FAILED);
        fixtureService = new FixtureService(snsTestServer.issuer(), SnsAuthOptions.defaults()) {
            @Override
            protected void validateTokenSign(JWT idToken, String nonceValue) {
                throw policyRejection;
            }
        };
        token(signed(claims().build(), rsaKey, JWSAlgorithm.RS256));
        assertSame(policyRejection, assertThrows(CmException.class, () -> callback("expected-nonce")));
    }

    @Test
    void cannotBypassMandatoryValidationWithNoOpLegacyHook() throws Exception {
        // 외부 override가 검증을 생략하더라도 필수 private 검증은 위조 서명을 먼저 거부해야 한다.
        fixtureService = new FixtureService(snsTestServer.issuer(), SnsAuthOptions.defaults()) {
            @Override
            protected void validateTokenSign(JWT idToken, String nonceValue) {
                // 일부 레거시 구현이 검증을 수행하지 않는 상황을 의도적으로 재현한다.
            }
        };
        RSAKey attackerKey = new RSAKeyGenerator(2048).keyID("fixture-key").generate();
        token(signed(claims().build(), attackerKey, JWSAlgorithm.RS256));
        assertRejected("expected-nonce");
    }

    private static class FixtureService extends AbstractOIDCSnsAuthService {
        private String configuration;
        private String observedConfiguration;
        private int initializations;

        private FixtureService(String issuer, SnsAuthOptions snsAuthOptions) {
            super("test-client", "fixture-secret", issuer, "openid", "http://localhost/callback", 7, snsAuthOptions);
            configuration = "configured";
        }

        @Override
        protected void init() {
            initializations++;
            observedConfiguration = configuration;
            super.init();
        }

        @Override
        public String getSnsSite() {
            return "fixture";
        }
    }
}
