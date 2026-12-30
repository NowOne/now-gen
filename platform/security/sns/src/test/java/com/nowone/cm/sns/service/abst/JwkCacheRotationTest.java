package com.nowone.cm.sns.service.abst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.oauth2.sdk.http.HTTPRequest;
import com.nimbusds.oauth2.sdk.http.HTTPResponse;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.OauthSnsAuthService;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.sns.service.impl.AppleOIDCSnsAuthService;
import com.nowone.cm.sns.service.impl.GoogleOIDCSnsAuthService;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

/** 실제 HTTP/RSA 공개 콜백으로 cache generation·키 회전·유한 통신·오류 redaction을 검증한다. */
class JwkCacheRotationTest {
    private static final String DISCOVERY = "/.well-known/openid-configuration";
    private static final String STATE = "fixture-state-sensitive-marker";
    private static final String NONCE = "fixture-nonce-sensitive-marker";
    private static final String CODE = "fixture-code-sensitive-marker";
    private static final String SECRET = "fixture-secret-sensitive-marker";
    private LocalProvider localProvider;
    private RSAKey rsaKey;
    private FixtureService fixtureService;
    private String lastToken;

    @BeforeEach
    void prepareIndependentProvider() throws Exception {
        // 각 테스트는 독립 포트/개인키/서비스 인스턴스를 사용하므로 전역 캐시의 우연한 hit가 없다.
        localProvider = new LocalProvider();
        rsaKey = new RSAKeyGenerator(2048).keyID("first-key").generate();
        discovery("/jwks");
        keys("/jwks", rsaKey);
        fixtureService = new FixtureService(localProvider.issuer(), SnsAuthOptions.defaults());
    }

    @AfterEach
    void closeIndependentProvider() {
        localProvider.close();
    }

    @Test
    void reusesRemoteKeyCacheAcrossDifferentTokenExchanges() throws Exception {
        // 두 개의 코드 교환은 각각 수행하되 같은 metadata generation의 JWKS는 한 번만 조회한다.
        token(rsaKey, JWSAlgorithm.RS256, "test-client");
        assertEquals("member-1", callback().getSubject());
        assertEquals("member-1", callback().getSubject());
        assertEquals(2, localProvider.count("/token"));
        assertEquals(1, localProvider.count(DISCOVERY));
        assertEquals(1, localProvider.count("/jwks"));
    }

    @Test
    void refreshesUnknownKidWithoutRetryingCodeExchange() throws Exception {
        // 새 kid는 Nimbus의 재조회로 회전하지만 이미 소비한 인가 코드를 다시 교환하지 않는다.
        token(rsaKey, JWSAlgorithm.RS256, "test-client");
        callback();
        RSAKey rotatedKey = new RSAKeyGenerator(2048).keyID("rotated-key").generate();
        keys("/jwks", rotatedKey);
        token(rotatedKey, JWSAlgorithm.RS256, "test-client");
        assertEquals("member-1", callback().getSubject());
        assertEquals(2, localProvider.count("/jwks"));
        assertEquals(2, localProvider.count("/token"));
    }

    @Test
    void retainsCacheWhenDiscoveryReplacesMetadataWithEqualValues() throws Exception {
        // discovery 객체가 새로 생성되어도 값이 같으면 검증기/키 캐시를 불필요하게 버리지 않는다.
        token(rsaKey, JWSAlgorithm.RS256, "test-client");
        callback();
        fixtureService.expireDiscovery();
        callback();
        assertEquals(2, localProvider.count(DISCOVERY));
        assertEquals(1, localProvider.count("/jwks"));
    }

    @Test
    void replacesCacheWhenTrustedDiscoveryChangesJwksUri() throws Exception {
        // 새 주소는 token header가 아니라 재조회한 신뢰 discovery에서만 받아들인다.
        token(rsaKey, JWSAlgorithm.RS256, "test-client");
        callback();
        RSAKey rotatedKey = new RSAKeyGenerator(2048).keyID("first-key").generate();
        discovery("/new-jwks");
        keys("/new-jwks", rotatedKey);
        token(rotatedKey, JWSAlgorithm.RS256, "test-client");
        fixtureService.expireDiscovery();
        assertEquals("member-1", callback().getSubject());
        assertEquals(1, localProvider.count("/jwks"));
        assertEquals(1, localProvider.count("/new-jwks"));
    }

    @Test
    void detectsInPlaceMetadataJwksMutation() throws Exception {
        // 동일 metadata 인스턴스를 수정해도 이전 키의 same-kid cache를 잘못 재사용하지 않는다.
        token(rsaKey, JWSAlgorithm.RS256, "test-client");
        callback();
        RSAKey rotatedKey = new RSAKeyGenerator(2048).keyID("first-key").generate();
        keys("/new-jwks", rotatedKey);
        token(rotatedKey, JWSAlgorithm.RS256, "test-client");
        fixtureService.changeJwksUri(localProvider.issuer() + "/new-jwks");
        assertEquals("member-1", callback().getSubject());
        assertEquals(1, localProvider.count("/new-jwks"));
        assertEquals(1, localProvider.count(DISCOVERY));
    }

    @Test
    void detectsInPlaceAlgorithmMutationAndRejectsRemovedAlgorithm() throws Exception {
        // advertised 알고리즘 축소는 즉시 적용하고 새 generation의 PS256만 허용한다.
        fixtureService = new FixtureService(
                localProvider.issuer(), new SnsAuthOptions(3000, 5000, Set.of(JWSAlgorithm.RS256, JWSAlgorithm.PS256)));
        token(rsaKey, JWSAlgorithm.RS256, "test-client");
        callback();
        fixtureService.changeAlgorithms(List.of(JWSAlgorithm.PS256));
        assertThrows(CmException.class, this::callback);
        token(rsaKey, JWSAlgorithm.PS256, "test-client");
        assertEquals("member-1", callback().getSubject());
        assertEquals(2, localProvider.count("/jwks"));
        assertEquals(3, localProvider.count("/token"));
    }

    @Test
    void detectsInPlaceEndpointMutation() throws Exception {
        // token endpoint 변경도 fingerprint에 포함하여 새 endpoint와 새 키 캐시를 함께 게시한다.
        token(rsaKey, JWSAlgorithm.RS256, "test-client");
        callback();
        localProvider.respond("/token-next", localProvider.body("/token"), 200);
        fixtureService.changeTokenEndpoint(localProvider.issuer() + "/token-next");
        callback();
        assertEquals(1, localProvider.count("/token"));
        assertEquals(1, localProvider.count("/token-next"));
        assertEquals(2, localProvider.count("/jwks"));
    }

    @Test
    void rebuildsValidatorForChangedClientInsteadOfUsingMemoizedAudience() throws Exception {
        // protected 설정의 clientId가 달라지면 이전 ClientID 메모를 검증 audience로 계속 쓰지 않는다.
        token(rsaKey, JWSAlgorithm.RS256, "test-client");
        callback();
        fixtureService.changeClient("next-client");
        token(rsaKey, JWSAlgorithm.RS256, "next-client");
        assertEquals("member-1", callback().getSubject());
        assertEquals(2, localProvider.count("/jwks"));
    }

    @Test
    void keepsLegacyValidationOnRequestGenerationDuringMetadataMutation() throws Exception {
        // 코드 교환 중 metadata가 바뀌어도 한 요청의 필수 검증과 기본 legacy 훅은 같은 generation을 쓴다.
        fixtureService = new FixtureService(
                localProvider.issuer(), new SnsAuthOptions(3000, 5000, Set.of(JWSAlgorithm.RS256, JWSAlgorithm.PS256)));
        token(rsaKey, JWSAlgorithm.RS256, "test-client");
        fixtureService.afterToken = () -> fixtureService.changeAlgorithms(List.of(JWSAlgorithm.PS256));
        assertEquals("member-1", callback().getSubject());
        fixtureService.afterToken = null;
        assertThrows(CmException.class, this::callback);
        assertEquals(2, localProvider.count("/token"));
    }

    @Test
    void rejectsDelayedDiscoveryWithinConfiguredReadTimeout() {
        // 무응답 fixture를 latch로 유지한다. 짧은 read timeout이 끝나면 서버 응답을 기다리지 않고 실패한다.
        localProvider.hold(DISCOVERY);
        fixtureService =
                new FixtureService(localProvider.issuer(), new SnsAuthOptions(1000, 150, Set.of(JWSAlgorithm.RS256)));
        assertTimeout(
                Duration.ofSeconds(4),
                () -> assertThrows(CmException.class, () -> fixtureService.getAuthUrl(STATE, NONCE)));
        assertEquals(1, localProvider.count(DISCOVERY));
        assertEquals(0, localProvider.count("/token"));
    }

    @Test
    void rejectsDelayedTokenExchangeWithoutRetry() throws Exception {
        // token POST의 실패를 재시도로 바꾸지 않으며 connect/read 설정값을 실제 전송 seam에서 확인한다.
        token(rsaKey, JWSAlgorithm.RS256, "test-client");
        localProvider.hold("/token");
        fixtureService =
                new FixtureService(localProvider.issuer(), new SnsAuthOptions(1000, 150, Set.of(JWSAlgorithm.RS256)));
        fixtureService.getAuthUrl(STATE, NONCE);
        assertTimeout(Duration.ofSeconds(4), () -> assertThrows(CmException.class, this::callback));
        assertEquals(1, localProvider.count("/token"));
        assertEquals(1000, fixtureService.observedConnectTimeout);
        assertEquals(150, fixtureService.observedReadTimeout);
    }

    @Test
    void rejectsDelayedJwksWithinConfiguredReadTimeout() throws Exception {
        // token 응답이 정상이더라도 JWKS 조회가 끝나지 않으면 검증 생략 없이 제한 시간 내 거부한다.
        token(rsaKey, JWSAlgorithm.RS256, "test-client");
        localProvider.hold("/jwks");
        fixtureService =
                new FixtureService(localProvider.issuer(), new SnsAuthOptions(1000, 150, Set.of(JWSAlgorithm.RS256)));
        fixtureService.getAuthUrl(STATE, NONCE);
        assertTimeout(Duration.ofSeconds(4), () -> assertThrows(CmException.class, this::callback));
        assertEquals(1, localProvider.count("/token"));
        assertEquals(1, localProvider.count("/jwks"));
    }

    @Test
    void rejectsBadSignatureWithoutRetryingCodeExchange() throws Exception {
        // 알려진 kid의 불량 서명을 키 회전이나 코드 재교환으로 성공시키지 않는다.
        RSAKey attackerKey = new RSAKeyGenerator(2048).keyID("first-key").generate();
        token(attackerKey, JWSAlgorithm.RS256, "test-client");
        assertThrows(CmException.class, this::callback);
        assertEquals(1, localProvider.count("/token"));
    }

    @Test
    void doesNotExposeRemoteTokenErrorDescription() {
        // 공급자가 민감값을 error_description에 반사해도 오류 메시지/전체 stack trace에 나타나지 않는다.
        localProvider.respond("/token", """
                {"error":"invalid_grant","error_description":"%s %s %s %s"}
                """.formatted(SECRET, STATE, CODE, NONCE), 400);
        assertSafeFailure(assertThrows(CmException.class, this::callback));
    }

    @Test
    void redactsTechnicalCauseWhileRetainingSafeCauseTypeAndStack() {
        // raw IOException 메시지를 일반 cause chain에 붙이면 전역 예외 로깅이 누출하므로 safe cause만 노출한다.
        fixtureService.tokenFailure = new IOException(SECRET + " " + STATE + " " + CODE + " " + NONCE);
        CmException exception = assertThrows(CmException.class, this::callback);
        assertNotNull(exception.getCause());
        assertNotNull(exception.getCause().getStackTrace());
        assertSafeFailure(exception);
    }

    @Test
    void redactsMalformedTokenResponseIncludingReflectedCredentials() {
        // JSON/ID Token 파서의 예외 원문도 사용자 입력을 포함할 수 있으므로 전체 예외 출력으로 확인한다.
        localProvider.respond("/token", SECRET + " " + STATE + " " + CODE + " " + NONCE, 200);
        assertSafeFailure(assertThrows(CmException.class, this::callback));
    }

    @Test
    void doesNotLogAuthorizationUrlsOrCredentialsForBaseGoogleAndApple() {
        // 전체 URL 대신 고정 stage 로그만 허용한다. DEBUG와 throwable 출력까지 함께 검사한다.
        Logger rootLogger = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        Level previousLevel = rootLogger.getLevel();
        ListAppender<ILoggingEvent> listAppender = new ListAppender<>();
        listAppender.start();
        rootLogger.addAppender(listAppender);
        rootLogger.setLevel(Level.DEBUG);
        try {
            List<OauthSnsAuthService> services = List.of(
                    fixtureService,
                    new GoogleOIDCSnsAuthService(
                            "test-client", SECRET, localProvider.issuer(), "openid", "http://localhost/callback", 7),
                    new AppleOIDCSnsAuthService(
                            "test-client",
                            SECRET,
                            localProvider.issuer(),
                            "openid",
                            "http://localhost/callback",
                            7,
                            "post"));
            for (OauthSnsAuthService service : services) {
                service.getAuthUrl(STATE, NONCE);
            }
            StringBuilder output = new StringBuilder();
            for (ILoggingEvent event : listAppender.list) {
                output.append(event.getFormattedMessage());
                if (event.getThrowableProxy() != null) {
                    output.append(ThrowableProxyUtil.asString(event.getThrowableProxy()));
                }
            }
            assertNoSensitiveValues(output.toString());
            assertFalse(output.toString().contains("response_type=code"));
        } finally {
            rootLogger.detachAppender(listAppender);
            rootLogger.setLevel(previousLevel);
            listAppender.stop();
        }
    }

    private void assertSafeFailure(CmException exception) {
        StringWriter stringWriter = new StringWriter();
        exception.printStackTrace(new PrintWriter(stringWriter));
        assertNoSensitiveValues(stringWriter.toString());
    }

    private void assertNoSensitiveValues(String output) {
        for (String value : List.of(SECRET, STATE, CODE, NONCE)) {
            assertFalse(output.contains(value), "인증 민감값은 오류/로그 출력에서 제거되어야 합니다.");
        }
        assertFalse(output.contains("fixture-access-sensitive-marker"));
        if (lastToken != null) {
            assertFalse(output.contains(lastToken), "전체 ID Token은 오류/로그 출력에서 제거되어야 합니다.");
        }
    }

    private void discovery(String keyPath) {
        String issuer = localProvider.issuer();
        localProvider.respond(DISCOVERY, """
                {"issuer":"%s","authorization_endpoint":"%s/auth","token_endpoint":"%s/token",
                "jwks_uri":"%s%s","response_types_supported":["code"],"subject_types_supported":["public"],
                "id_token_signing_alg_values_supported":["RS256","PS256"]}
                """.formatted(issuer, issuer, issuer, issuer, keyPath), 200);
    }

    private void keys(String path, RSAKey key) {
        localProvider.respond(path, new JWKSet(key.toPublicJWK()).toString(), 200);
    }

    private void token(RSAKey key, JWSAlgorithm algorithm, String audience) throws Exception {
        JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .issuer(localProvider.issuer())
                .subject("member-1")
                .audience(audience)
                .issueTime(new Date())
                .expirationTime(new Date(System.currentTimeMillis() + 300000))
                .claim("nonce", NONCE)
                .build();
        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader.Builder(algorithm).keyID(key.getKeyID()).build(), claimsSet);
        signedJWT.sign(new RSASSASigner(key));
        lastToken = signedJWT.serialize();
        localProvider.respond("/token", """
                {"access_token":"fixture-access-sensitive-marker","token_type":"Bearer","id_token":"%s"}
                """.formatted(lastToken), 200);
    }

    private SnsUserInfo callback() {
        return fixtureService.snsUserInfo(CODE, STATE, NONCE);
    }

    private static final class FixtureService extends AbstractOIDCSnsAuthService {
        private Runnable afterToken;
        private IOException tokenFailure;
        private int observedConnectTimeout;
        private int observedReadTimeout;

        private FixtureService(String issuer, SnsAuthOptions snsAuthOptions) {
            super("test-client", SECRET, issuer, "openid", "http://localhost/callback", 7, snsAuthOptions);
        }

        @Override
        public String getSnsSite() {
            return "fixture";
        }

        private synchronized void expireDiscovery() {
            cacheTime = 0;
        }

        private synchronized void changeJwksUri(String uri) {
            opMetadata.setJWKSetURI(URI.create(uri));
        }

        private synchronized void changeAlgorithms(List<JWSAlgorithm> algorithms) {
            opMetadata.setIDTokenJWSAlgs(algorithms);
        }

        private synchronized void changeTokenEndpoint(String uri) {
            opMetadata.setTokenEndpointURI(URI.create(uri));
        }

        private synchronized void changeClient(String clientId) {
            this.clientId = clientId;
        }

        @Override
        protected HTTPResponse sendHttpRequest(HTTPRequest httpRequest) throws IOException {
            observedConnectTimeout = httpRequest.getConnectTimeout();
            observedReadTimeout = httpRequest.getReadTimeout();
            if (tokenFailure != null) {
                throw tokenFailure;
            }
            HTTPResponse response = super.sendHttpRequest(httpRequest);
            if (afterToken != null) {
                afterToken.run();
            }
            return response;
        }
    }

    /** 이 클래스 전용 fixture: 요청 횟수와 latch 지연을 관찰하며 공유 helper/다른 lane을 수정하지 않는다. */
    private static final class LocalProvider implements AutoCloseable {
        private record Response(String body, int status) {}

        private final HttpServer httpServer;
        private final ExecutorService executorService = Executors.newVirtualThreadPerTaskExecutor();
        private final Map<String, Response> responses = new ConcurrentHashMap<>();
        private final Map<String, AtomicInteger> counts = new ConcurrentHashMap<>();
        private final Map<String, CountDownLatch> gates = new ConcurrentHashMap<>();

        private LocalProvider() throws IOException {
            httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            httpServer.setExecutor(executorService);
            httpServer.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                counts.computeIfAbsent(path, ignored -> new AtomicInteger()).incrementAndGet();
                try {
                    exchange.getRequestBody().readAllBytes();
                    CountDownLatch gate = gates.get(path);
                    if (gate != null && !gate.await(5, TimeUnit.SECONDS)) {
                        return;
                    }
                    Response response = responses.getOrDefault(path, new Response("{}", 404));
                    byte[] body = response.body().getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(response.status(), body.length);
                    try (OutputStream outputStream = exchange.getResponseBody()) {
                        outputStream.write(body);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (IOException e) {
                    // timeout 테스트에서 클라이언트가 먼저 연결을 닫는 정상 fixture 정리 경로다.
                } finally {
                    exchange.close();
                }
            });
            httpServer.start();
        }

        private String issuer() {
            return "http://127.0.0.1:" + httpServer.getAddress().getPort();
        }

        private void respond(String path, String body, int status) {
            responses.put(path, new Response(body, status));
        }

        private String body(String path) {
            return responses.get(path).body();
        }

        private void hold(String path) {
            gates.put(path, new CountDownLatch(1));
        }

        private int count(String path) {
            AtomicInteger count = counts.get(path);
            return count == null ? 0 : count.get();
        }

        @Override
        public void close() {
            gates.values().forEach(CountDownLatch::countDown);
            httpServer.stop(0);
            executorService.shutdownNow();
        }
    }
}
