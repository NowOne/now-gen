package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.sns.service.SnsInterService;
import com.nowone.cm.sns.service.SnsServiceFactory;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.sns.service.impl.GoogleOIDCSnsAuthService;
import com.sun.net.httpserver.HttpServer;
import java.net.CookieManager;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.util.UriComponentsBuilder;

/** 격리 서버만 호출한다. 실제 Google discovery를 제외한 인가 요청과 콜백은 외부로 전송하지 않는다. */
class GoogleSsoDiscoveryTest {
    /** 시험용 앱으로 실제 인증 URL을 구성하고 동의를 취소한 세션에서 계정 연결과 로그인 기록이 생기지 않는지 확인한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOWJS_GOOGLE_DISCOVERY", matches = "true")
    void startsGoogleLoginWithoutSendingCredentialsAndCancelsLocally(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory);
                HttpClient client = HttpClient.newBuilder()
                        .cookieHandler(new CookieManager())
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build()) {
            assertEquals(
                    "fixture-client",
                    data.bean(SnsServiceFactory.class).get("google").getClientId());
            URI origin = URI.create("http://127.0.0.1:" + data.port());
            Map<String, Object> before = counts(data);
            HttpResponse<Void> response = get(client, origin.resolve("/cm/sns/auth/google"));
            assertEquals(302, response.statusCode());
            URI location = URI.create(response.headers().firstValue("Location").orElseThrow());
            assertEquals(
                    "https://accounts.google.com/o/oauth2/v2/auth",
                    location.toString().split("\\?", 2)[0]);
            Map<String, String> params = UriComponentsBuilder.fromUri(location)
                    .build(true)
                    .getQueryParams()
                    .toSingleValueMap();
            assertEquals("fixture-client", params.get("client_id"));
            assertEquals("code", params.get("response_type"));
            assertEquals("openid profile email", URLDecoder.decode(params.get("scope"), StandardCharsets.UTF_8));
            assertEquals(
                    "https://fixture.example.test/cm/sns/result/google",
                    URLDecoder.decode(params.get("redirect_uri"), StandardCharsets.UTF_8));
            assertFalse(params.containsKey("client_secret"));
            assertNotNull(params.get("nonce"));
            assertFalse(params.get("nonce").isBlank());
            String state = params.get("state");
            assertNotNull(state);
            assertFalse(state.isBlank());
            HttpResponse<Void> cancel =
                    get(client, origin.resolve("/cm/sns/result/google?error=access_denied&state=" + state));
            assertEquals(400, cancel.statusCode());
            assertEquals("/mng/login", redirectPath(client, origin.resolve("/adm")));
            assertEquals(before, counts(data));
        }
    }

    /** 같은 키로 서명한 토큰 중 현재 nonce만 허용하고 기존 테스트 계정의 접속과 성공 이력을 확인한다. */
    @Test
    void exchangesSignedTokenWithLocalProvider(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.HR);
                HttpClient client = HttpClient.newBuilder()
                        .cookieHandler(new CookieManager())
                        .build()) {
            URI origin = URI.create("http://127.0.0.1:" + data.port());
            SnsUserInfo profile = new SnsUserInfo("google", null, "test-subject");
            ScopedValue.where(
                            CmScopedHelper.CTX,
                            new CmRequestContext("sso", "fixture", "corpcompany0001", CmConst.Tenant.NO_SCHEMA))
                    .run(() -> data.bean(SnsInterService.class).newSnsUser("sysuseroid", profile));
            Map<String, Object> before = counts(data);
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            try {
                String issuer = "http://127.0.0.1:" + server.getAddress().getPort();
                RSAKey key = new RSAKeyGenerator(2048).keyID("fixture").generate();
                AtomicReference<String> token = new AtomicReference<>();
                AtomicInteger exchanges = new AtomicInteger();
                server.createContext("/", exchange -> {
                    String body = switch (exchange.getRequestURI().getPath()) {
                        case "/.well-known/openid-configuration" -> """
                                {"issuer":"%1$s","authorization_endpoint":"%1$s/auth","token_endpoint":"%1$s/token",
                                 "jwks_uri":"%1$s/jwks","response_types_supported":["code"],"subject_types_supported":["public"],
                                 "id_token_signing_alg_values_supported":["RS256"]}
                                """.formatted(issuer);
                        case "/jwks" -> new JWKSet(key.toPublicJWK()).toString();
                        case "/token" -> {
                            exchanges.incrementAndGet();
                            yield """
                                    {"access_token":"fixture","token_type":"Bearer","id_token":"%s"}
                                    """.formatted(token.get());
                        }
                        default -> throw new IllegalArgumentException();
                    };
                    try (exchange) {
                        exchange.getRequestBody().readAllBytes();
                        exchange.getResponseHeaders().set("Content-Type", "application/json");
                        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                        exchange.sendResponseHeaders(200, bytes.length);
                        exchange.getResponseBody().write(bytes);
                    }
                });
                server.start();
                data.bean(SnsServiceFactory.class)
                        .put(new GoogleOIDCSnsAuthService(
                                "fixture-client",
                                "fixture-secret",
                                issuer,
                                "openid profile email",
                                origin + "/cm/sns/result/"));
                for (boolean valid : new boolean[] {false, true}) {
                    HttpResponse<Void> start = get(client, origin.resolve("/cm/sns/auth/google"));
                    assertEquals(302, start.statusCode());
                    URI location =
                            URI.create(start.headers().firstValue("Location").orElseThrow());
                    Map<String, String> params = UriComponentsBuilder.fromUri(location)
                            .build(true)
                            .getQueryParams()
                            .toSingleValueMap();
                    token.set(sign(key, issuer, valid ? params.get("nonce") : "unrelated"));
                    HttpResponse<Void> callback = get(
                            client, origin.resolve("/cm/sns/result/google?code=fixture&state=" + params.get("state")));
                    if (!valid) {
                        assertEquals(1, exchanges.get());
                        assertEquals(400, callback.statusCode());
                        assertEquals(before, counts(data));
                        assertEquals("/mng/login", redirectPath(client, origin.resolve("/adm")));
                    } else {
                        assertEquals(2, exchanges.get());
                        assertEquals(302, callback.statusCode());
                        assertEquals(
                                1,
                                data.jdbc()
                                        .queryForObject(
                                                "select count(*) from now_login_in_user where user_oid='sysuseroid' and expired_yn='N'",
                                                Integer.class));
                        assertEquals(
                                1,
                                data.jdbc()
                                        .queryForObject(
                                                "select count(*) from now_login_history where user_oid='sysuseroid' and comp_oid='corpcompany0001' and success_yn='Y' and auth_type='ALK'",
                                                Integer.class));
                        // SNS는 USER 역할을 유지한다. 로그인은 재사용되지만 관리자 화면은 차단되어야 한다.
                        assertEquals("/adm", redirectPath(client, origin.resolve("/cm/sns/auth/google")));
                        assertEquals("/error/denied", redirectPath(client, origin.resolve("/adm")));
                        assertEquals(
                                403,
                                get(client, origin.resolve("/error/denied")).statusCode());
                        assertEquals(
                                1,
                                data.jdbc()
                                        .update(
                                                "update now_login_in_user set expired_yn='Y' where user_oid='sysuseroid' and expired_yn='N'"));
                        assertEquals("/mng/login", redirectPath(client, origin.resolve("/adm")));
                    }
                }
            } finally {
                server.stop(0);
            }
        }
    }

    private static String sign(RSAKey key, String issuer, String nonce) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject("test-subject")
                .audience("fixture-client")
                .issueTime(new Date())
                .expirationTime(new Date(System.currentTimeMillis() + 300000))
                .claim("nonce", nonce)
                .build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    private static String redirectPath(HttpClient client, URI uri) throws Exception {
        HttpResponse<Void> response = get(client, uri);
        assertEquals(302, response.statusCode());
        return URI.create(response.headers().firstValue("Location").orElseThrow())
                .getPath();
    }

    private static HttpResponse<Void> get(HttpClient client, URI uri) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();
        return client.send(request, HttpResponse.BodyHandlers.discarding());
    }

    private static Map<String, Object> counts(E2eData data) {
        return data.jdbc().queryForMap("""
                select (select count(*) from now_login_alk) as links,
                       (select count(*) from now_login_in_user) as sessions,
                       (select count(*) from now_login_history where success_yn='Y') as successes
                """);
    }
}
