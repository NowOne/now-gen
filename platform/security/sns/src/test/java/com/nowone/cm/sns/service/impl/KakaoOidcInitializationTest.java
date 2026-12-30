package com.nowone.cm.sns.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 실제 Kakao 생성자와 공개 요청 경계를 로컬 OIDC 공급자에 연결하여 지연 초기화 회귀를 검증한다. */
class KakaoOidcInitializationTest {
    private static final String CLIENT_ID = "fixture-client";
    private static final String CLIENT_SECRET = "fixture-secret";
    private static final String SCOPE = "openid account_email profile";

    @ParameterizedTest(name = "[{index}] mode={0}")
    @ValueSource(strings = {"basic", "post"})
    void constructsWithoutDiscoveryAndInitializesOnFirstAuthRequest(String kakaoClientSend) throws Exception {
        recordCase("constructsWithoutDiscoveryAndInitializesOnFirstAuthRequest", kakaoClientSend);
        // 하위 클래스나 대역 없이 생성한다. 생성 중에는 discovery와 키 조회를 포함한 통신이 없어야 한다.
        try (LocalProvider localProvider = new LocalProvider(false)) {
            KakaoOIDCSnsAuthService kakaoOIDCSnsAuthService = service(localProvider, kakaoClientSend);
            assertCounts(localProvider, 0, 0, 0);
            assertEquals("kakao", kakaoOIDCSnsAuthService.getSnsSite());

            // 첫 요청에서만 metadata를 준비하고 호출자가 지정한 설정·state·nonce를 보존한다.
            assertAuthUrl(
                    kakaoOIDCSnsAuthService.getAuthUrl("first-state", "first-nonce"),
                    localProvider,
                    "first-state",
                    "first-nonce");
            assertCounts(localProvider, 1, 0, 0);
            assertAuthUrl(
                    kakaoOIDCSnsAuthService.getAuthUrl("second-state", "second-nonce"),
                    localProvider,
                    "second-state",
                    "second-nonce");
            assertCounts(localProvider, 1, 0, 0);
        }
    }

    @ParameterizedTest(name = "[{index}] mode={0}")
    @ValueSource(strings = {"basic", "post"})
    void initializesOnFirstCallbackAndPreservesClientAuthentication(String kakaoClientSend) throws Exception {
        recordCase("initializesOnFirstCallbackAndPreservesClientAuthentication", kakaoClientSend);
        try (LocalProvider localProvider = new LocalProvider(false)) {
            KakaoOIDCSnsAuthService kakaoOIDCSnsAuthService = service(localProvider, kakaoClientSend);
            assertCounts(localProvider, 0, 0, 0);

            // getAuthUrl 없이 callback으로 시작한다. 실제 RSA 서명·nonce 검증을 통과한 프로필만 반환되어야 한다.
            for (int index = 1; index <= 2; index++) {
                SnsUserInfo snsUserInfo =
                        kakaoOIDCSnsAuthService.snsUserInfo("code-" + index, "state-" + index, "nonce-" + index);
                assertEquals("member-" + index, snsUserInfo.getSubject());
                assertEquals("kakao", snsUserInfo.getAlkSite());
                assertEquals("member" + index + "@example.test", snsUserInfo.getEmail());
                assertEquals("Member " + index, snsUserInfo.getName());
                assertCounts(localProvider, 1, index, 1);
            }

            // 두 번의 code 교환 모두 인증 방식을 검사한다. 본문·헤더의 비밀 값은 로그에 출력하지 않는다.
            assertEquals(2, localProvider.tokenRequests.size());
            for (int index = 0; index < 2; index++) {
                TokenRequest tokenRequest = localProvider.tokenRequests.get(index);
                assertEquals("code-" + (index + 1), tokenRequest.form().get("code"));
                assertEquals("authorization_code", tokenRequest.form().get("grant_type"));
                assertEquals(
                        localProvider.issuer() + "/callback/kakao",
                        tokenRequest.form().get("redirect_uri"));
                if ("basic".equals(kakaoClientSend)) {
                    String expected = "Basic "
                            + Base64.getEncoder()
                                    .encodeToString((CLIENT_ID + ":" + CLIENT_SECRET).getBytes(StandardCharsets.UTF_8));
                    assertTrue(expected.equals(tokenRequest.authorization()), "Basic 인증 헤더가 일치해야 한다.");
                    assertFalse(tokenRequest.form().containsKey("client_secret"));
                } else {
                    assertNull(tokenRequest.authorization());
                    assertEquals(CLIENT_ID, tokenRequest.form().get("client_id"));
                    assertTrue(CLIENT_SECRET.equals(tokenRequest.form().get("client_secret")), "폼 인증 비밀이 일치해야 한다.");
                }
            }
        }
    }

    @ParameterizedTest(name = "[{index}] mode={0}")
    @ValueSource(strings = {"basic", "post"})
    void defersDiscoveryFailureUntilFirstRequest(String kakaoClientSend) throws Exception {
        recordCase("defersDiscoveryFailureUntilFirstRequest", kakaoClientSend);
        // HTTP 오류가 아닌 잘못된 metadata를 반환한다. 생성 성공과 최초 요청 실패의 시점을 분리한다.
        try (LocalProvider localProvider = new LocalProvider(true)) {
            KakaoOIDCSnsAuthService kakaoOIDCSnsAuthService = service(localProvider, kakaoClientSend);
            assertCounts(localProvider, 0, 0, 0);
            assertThrows(CmException.class, () -> kakaoOIDCSnsAuthService.getAuthUrl("state", "nonce"));
            assertCounts(localProvider, 1, 0, 0);
        }
    }

    /** XML suite 출력에 비밀 없는 논리 ID를 호출당 한 번만 남긴다. 표시명 순서로 메서드를 추정하지 않는다. */
    private static void recordCase(String method, String mode) {
        System.out.println("KAKAO_OIDC_CASE KakaoOidcInitializationTest#" + method + "[mode=" + mode + "]");
    }

    private static KakaoOIDCSnsAuthService service(LocalProvider localProvider, String kakaoClientSend) {
        return new KakaoOIDCSnsAuthService(
                CLIENT_ID,
                CLIENT_SECRET,
                localProvider.issuer(),
                SCOPE,
                localProvider.issuer() + "/callback",
                7,
                kakaoClientSend,
                new SnsAuthOptions(1000, 2000, Set.of(JWSAlgorithm.RS256)));
    }

    private static void assertAuthUrl(String value, LocalProvider localProvider, String state, String nonce) {
        URI uri = URI.create(value);
        assertEquals(localProvider.issuer() + "/authorize", value.substring(0, value.indexOf('?')));
        Map<String, String> query = decodeForm(uri.getRawQuery());
        assertEquals(CLIENT_ID, query.get("client_id"));
        assertEquals(SCOPE, query.get("scope"));
        assertEquals(localProvider.issuer() + "/callback/kakao", query.get("redirect_uri"));
        assertEquals("code", query.get("response_type"));
        assertEquals(state, query.get("state"));
        assertEquals(nonce, query.get("nonce"));
    }

    private static void assertCounts(LocalProvider localProvider, int discovery, int token, int jwks) {
        assertEquals(discovery, localProvider.discoveryCount.get(), "discovery 요청 수");
        assertEquals(token, localProvider.tokenRequests.size(), "token 요청 수");
        assertEquals(jwks, localProvider.jwksCount.get(), "JWKS 요청 수");
    }

    /** URL과 token 폼을 같은 UTF-8 규칙으로 해석하되 원본 비밀 값은 출력하지 않는다. */
    private static Map<String, String> decodeForm(String encoded) {
        Map<String, String> result = new LinkedHashMap<>();
        for (String pair : encoded.split("&")) {
            String[] parts = pair.split("=", 2);
            result.put(
                    URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                    parts.length == 2 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "");
        }
        return Map.copyOf(result);
    }

    private record TokenRequest(String authorization, Map<String, String> form) {}

    /** 사례마다 독립 서버·키를 소유하고 관찰 값만 thread-safe하게 테스트 스레드에 전달한다. */
    private static final class LocalProvider implements AutoCloseable {
        private final HttpServer httpServer;
        private final AtomicInteger discoveryCount = new AtomicInteger();
        private final AtomicInteger jwksCount = new AtomicInteger();
        private final List<TokenRequest> tokenRequests = new CopyOnWriteArrayList<>();

        private LocalProvider(boolean invalidMetadata) throws Exception {
            // 서버 시작 전에 키와 응답을 준비하여 생성 실패 시 실행 중인 서버가 남지 않게 한다.
            RSAKey rsaKey = new RSAKeyGenerator(2048).keyID("kakao-fixture-key").generate();
            httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            String metadata = invalidMetadata ? "{}" : """
                {"issuer":"%s","authorization_endpoint":"%s/authorize","token_endpoint":"%s/token",
                "jwks_uri":"%s/jwks","response_types_supported":["code"],"subject_types_supported":["public"],
                "id_token_signing_alg_values_supported":["RS256"],
                "token_endpoint_auth_methods_supported":["client_secret_basic","client_secret_post"]}
                """.formatted(issuer(), issuer(), issuer(), issuer());
            String jwks = new JWKSet(rsaKey.toPublicJWK()).toString();
            Map<String, String> responses = Map.of(
                    "code-1", tokenResponse(rsaKey, 1),
                    "code-2", tokenResponse(rsaKey, 2));
            httpServer.createContext("/.well-known/openid-configuration", exchange -> {
                discoveryCount.incrementAndGet();
                respond(exchange, metadata);
            });
            httpServer.createContext("/jwks", exchange -> {
                jwksCount.incrementAndGet();
                respond(exchange, jwks);
            });
            httpServer.createContext("/token", exchange -> {
                Map<String, String> form =
                        decodeForm(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                tokenRequests.add(new TokenRequest(exchange.getRequestHeaders().getFirst("Authorization"), form));
                respond(exchange, responses.getOrDefault(form.get("code"), "{}"));
            });
            httpServer.start();
        }

        private String issuer() {
            return "http://127.0.0.1:" + httpServer.getAddress().getPort();
        }

        /** 실계정 없이 공개 JWKS로 검증 가능한 RS256 토큰만 만든다. 개인키는 응답·로그에 포함하지 않는다. */
        private String tokenResponse(RSAKey rsaKey, int index) throws Exception {
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .issuer(issuer())
                    .audience(CLIENT_ID)
                    .subject("member-" + index)
                    .issueTime(new Date())
                    .expirationTime(new Date(System.currentTimeMillis() + 600000))
                    .claim("nonce", "nonce-" + index)
                    .claim("name", "Member " + index)
                    .claim("email", "member" + index + "@example.test")
                    .build();
            SignedJWT signedJWT = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256)
                            .keyID("kakao-fixture-key")
                            .build(),
                    claims);
            signedJWT.sign(new RSASSASigner(rsaKey));
            return """
                {"access_token":"fixture-access","token_type":"Bearer","id_token":"%s"}
                """.formatted(signedJWT.serialize());
        }

        private static void respond(HttpExchange httpExchange, String body) throws IOException {
            try (httpExchange) {
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                httpExchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                httpExchange.sendResponseHeaders(200, bytes.length);
                httpExchange.getResponseBody().write(bytes);
            }
        }

        /** 기본 서버 executor를 함께 종료하며 다른 사례나 전역 네트워크 설정에 영향을 주지 않는다. */
        @Override
        public void close() {
            httpServer.stop(0);
        }
    }
}
