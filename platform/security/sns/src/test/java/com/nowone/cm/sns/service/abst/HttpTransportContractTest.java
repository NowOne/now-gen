package com.nowone.cm.sns.service.abst;

import static org.junit.jupiter.api.Assertions.*;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.oauth2.sdk.http.HTTPRequest;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.SnsAuthOptions;
import com.nowone.cm.sns.service.impl.FacebookOauthSnsAuthService;
import com.nowone.cm.sns.service.impl.GithubOauthSnsAuthService;
import com.nowone.cm.sns.service.impl.GoogleOauthSnsAuthService;
import com.nowone.cm.sns.service.impl.KakaoOauthSnsAuthService;
import com.nowone.cm.sns.service.impl.LinkedInOauthSnsAuthService;
import com.nowone.cm.sns.service.impl.NaverOauthSnsAuthService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.slf4j.LoggerFactory;

/**
 * 실제 로컬 HTTP 경계에서 제한 시간·실패 변환·재시도 부재·진단 비밀 보호를 확인한다.
 * 지연은 sleep 대신 해제 가능한 latch로 제어하며 서버와 실행기를 항상 닫는다.
 */
class HttpTransportContractTest {
    private static final String CODE = "transport-secret-code-fixture";
    private static final String STATE = "transport-secret-state-fixture";
    private static final String NONCE = "transport-secret-nonce-fixture";
    private static final String TOKEN = "transport-secret-token-fixture";
    private static final String SECRET = "transport-secret-client-secret-fixture";
    private static final String RESPONSE = "transport-secret-response-fixture";
    private static final SnsAuthOptions SHORT_TIMEOUTS = new SnsAuthOptions(250, 200, Set.of(JWSAlgorithm.RS256));

    private enum Boundary {
        TOKEN,
        PROFILE
    }

    @Test
    void defaultAndExplicitTimeoutsReachEveryRequest() throws Exception {
        // 보호 전송 확장점에서 실제 요청 객체의 설정을 관찰한다. 외부 연결은 없다.
        try (TransportServer transportServer = new TransportServer()) {
            RecordingGoogle defaultService = new RecordingGoogle(transportServer);
            assertEquals(
                    "subject", defaultService.snsUserInfo(CODE, STATE, NONCE).getSubject());
            assertEquals(List.of(3000, 3000), defaultService.connectTimeouts);
            assertEquals(List.of(5000, 5000), defaultService.readTimeouts);
            RecordingGoogle customService = new RecordingGoogle(transportServer, SHORT_TIMEOUTS);
            assertEquals(
                    "subject", customService.snsUserInfo(CODE, STATE, NONCE).getSubject());
            assertEquals(List.of(250, 250), customService.connectTimeouts);
            assertEquals(List.of(200, 200), customService.readTimeouts);
        }
    }

    @ParameterizedTest
    @EnumSource(Boundary.class)
    void stalledTokenOrProfileTimesOutWithoutRetry(Boundary boundary) throws Exception {
        try (TransportServer transportServer = new TransportServer()) {
            transportServer.blockedBoundary = boundary;
            RecordingGoogle service = new RecordingGoogle(transportServer, SHORT_TIMEOUTS);
            long started = System.nanoTime();
            CmException failure = assertFailure(service);
            // 실패 경로가 서버에 도달했음을 확인하고 상한은 CI 여유를 두어 넉넉히 잡는다.
            assertTrue(transportServer.blockedRequest.await(2, TimeUnit.SECONDS));
            assertTrue(Duration.ofNanos(System.nanoTime() - started).compareTo(Duration.ofSeconds(10)) < 0);
            assertTrue(failure.getCause().getMessage().contains(SocketTimeoutException.class.getName()));
            assertEquals(1, transportServer.tokenRequests.get());
            assertEquals(boundary == Boundary.PROFILE ? 1 : 0, transportServer.profileRequests.get());
        }
    }

    @ParameterizedTest
    @EnumSource(Boundary.class)
    void nonJsonAndHttpFailuresHaveOneSanitizedCauseAndNoRetry(Boundary boundary) throws Exception {
        // 각 요청 실패 뒤 별도 서버를 정리하여 이전 지연·응답이 다음 사례에 섞이지 않게 한다.
        for (int status : List.of(200, 400, 500)) {
            try (TransportServer transportServer = new TransportServer()) {
                transportServer.failureBoundary = boundary;
                transportServer.failureStatus = status;
                transportServer.failureBody = "<html>" + RESPONSE + TOKEN + CODE + STATE + NONCE + "</html>";
                assertFailure(new RecordingGoogle(transportServer, SHORT_TIMEOUTS));
                assertEquals(1, transportServer.tokenRequests.get());
                assertEquals(boundary == Boundary.PROFILE ? 1 : 0, transportServer.profileRequests.get());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Boundary.class)
    void providerErrorDescriptionIsNotCopiedIntoExceptionOrLogs(Boundary boundary) throws Exception {
        try (TransportServer transportServer = new TransportServer();
                LogCapture logCapture = new LogCapture()) {
            transportServer.failureBoundary = boundary;
            transportServer.failureBody = "{\"error\":\"invalid_grant\",\"error_description\":\"" + RESPONSE + CODE
                    + STATE + NONCE + TOKEN + SECRET + "\"}";
            assertFailure(new RecordingGoogle(transportServer, SHORT_TIMEOUTS));
            assertSafe(logCapture.text());
            assertEquals(1, transportServer.tokenRequests.get());
            assertEquals(boundary == Boundary.PROFILE ? 1 : 0, transportServer.profileRequests.get());
        }
    }

    @ParameterizedTest
    @EnumSource(Boundary.class)
    void refusedConnectionUsesSnsFailureWithoutNestedCause(Boundary boundary) throws Exception {
        // 로컬에서 예약 후 반환한 포트를 사용한다. 비라우팅 외부 IP에 연결해 기다리지 않는다.
        int closedPort;
        try (ServerSocket serverSocket = new ServerSocket(0, 0, java.net.InetAddress.getLoopbackAddress())) {
            closedPort = serverSocket.getLocalPort();
        }
        String refused = "http://127.0.0.1:" + closedPort + "/refused";
        try (TransportServer transportServer = new TransportServer()) {
            String base = transportServer.base();
            GoogleOauthSnsAuthService service = new GoogleOauthSnsAuthService(
                    "client",
                    SECRET,
                    base + "/authorize",
                    boundary == Boundary.TOKEN ? refused : base + "/token",
                    boundary == Boundary.PROFILE ? refused : base + "/profile",
                    base + "/callback",
                    SHORT_TIMEOUTS);
            assertFailure(service);
            assertEquals(boundary == Boundary.TOKEN ? 0 : 1, transportServer.tokenRequests.get());
            assertEquals(0, transportServer.profileRequests.get());
        }
    }

    @Test
    void authorizationUrlsAreNotLoggedByAnyOauthProvider() {
        try (LogCapture logCapture = new LogCapture()) {
            for (AbstractOauthSnsAuthService service : List.of(
                    new GoogleOauthSnsAuthService("client", SECRET, "http://localhost/callback"),
                    new KakaoOauthSnsAuthService("client", SECRET, "http://localhost/callback"),
                    new NaverOauthSnsAuthService("client", SECRET, "http://localhost/callback"),
                    new FacebookOauthSnsAuthService("client", SECRET, "http://localhost/callback"),
                    new GithubOauthSnsAuthService("client", SECRET, "http://localhost/callback"),
                    new LinkedInOauthSnsAuthService("client", SECRET, "http://localhost/callback"))) {
                assertTrue(service.getAuthUrl(STATE, NONCE).contains(STATE));
            }
            assertSafe(logCapture.text());
            assertFalse(logCapture.text().contains("response_type=code"));
        }
    }

    @Test
    void sanitizerKeepsOnlyTypeAndStackInPublicCauseAndPreservesExistingSnsError() throws Exception {
        try (TransportServer transportServer = new TransportServer();
                LogCapture logCapture = new LogCapture()) {
            RecordingGoogle service = new RecordingGoogle(transportServer, SHORT_TIMEOUTS);
            IllegalStateException original = new IllegalStateException(RESPONSE + TOKEN + CODE + STATE + NONCE);
            original.addSuppressed(new IOException(SECRET));
            CmException failure = service.failure(original);
            assertEquals(CmErrorCode.SNS_FAILED.getErrorId(), failure.getErrorId());
            assertArrayEquals(original.getStackTrace(), failure.getCause().getStackTrace());
            assertTrue(failure.getCause().getMessage().contains(IllegalStateException.class.getName()));
            assertSanitized(failure);
            LoggerFactory.getLogger(HttpTransportContractTest.class).error("SNS fixture failed", failure);
            assertSafe(logCapture.text());
            CmException existing = new CmException(CmErrorCode.SNS_NONCE_INVALID);
            assertSame(existing, service.failure(existing));
        }
    }

    /** SNS_FAILED 하나와 원인 wrapper 하나만 노출되며 원문 cause 체인은 이어지지 않는다. */
    private static CmException assertFailure(AbstractOauthSnsAuthService service) {
        CmException failure = assertThrows(CmException.class, () -> service.snsUserInfo(CODE, STATE, NONCE));
        assertEquals(CmErrorCode.SNS_FAILED.getErrorId(), failure.getErrorId());
        assertSanitized(failure);
        return failure;
    }

    /** 일반 로깅과 동일한 Throwable 출력 경계에서 메시지·suppressed 원문 유출도 검사한다. */
    private static void assertSanitized(CmException failure) {
        assertNotNull(failure.getCause());
        assertEquals("SanitizedSnsCause", failure.getCause().getClass().getSimpleName());
        assertNull(failure.getCause().getCause());
        assertEquals(0, failure.getCause().getSuppressed().length);
        StringWriter stringWriter = new StringWriter();
        failure.printStackTrace(new PrintWriter(stringWriter));
        assertSafe(stringWriter.toString());
    }

    private static void assertSafe(String diagnostic) {
        for (String sensitive : List.of(CODE, STATE, NONCE, TOKEN, SECRET, RESPONSE)) {
            assertFalse(diagnostic.contains(sensitive), "민감 fixture가 진단 문자열에 노출됨");
        }
    }

    /** reflection 없이 실제 전송 직전의 공개 HTTPRequest 제한 시간 설정을 기록한다. */
    private static final class RecordingGoogle extends GoogleOauthSnsAuthService {
        private final List<Integer> connectTimeouts = new java.util.ArrayList<>();
        private final List<Integer> readTimeouts = new java.util.ArrayList<>();

        private RecordingGoogle(TransportServer transportServer) {
            super(
                    "client",
                    SECRET,
                    transportServer.base() + "/authorize",
                    transportServer.base() + "/token",
                    transportServer.base() + "/profile",
                    transportServer.base() + "/callback");
        }

        private RecordingGoogle(TransportServer transportServer, SnsAuthOptions snsAuthOptions) {
            super(
                    "client",
                    SECRET,
                    transportServer.base() + "/authorize",
                    transportServer.base() + "/token",
                    transportServer.base() + "/profile",
                    transportServer.base() + "/callback",
                    snsAuthOptions);
        }

        @Override
        protected void configureHttpRequest(HTTPRequest httpRequest) {
            super.configureHttpRequest(httpRequest);
            connectTimeouts.add(httpRequest.getConnectTimeout());
            readTimeouts.add(httpRequest.getReadTimeout());
        }

        private CmException failure(Throwable cause) {
            return snsFailure("OAuth fixture failure", cause);
        }
    }

    /** 토큰·프로필 경계를 분리하고 지연 latch와 요청 수를 소유하는 독립 서버 fixture. */
    private static final class TransportServer implements AutoCloseable {
        private final HttpServer httpServer;
        private final ExecutorService executorService = Executors.newVirtualThreadPerTaskExecutor();
        private final CountDownLatch release = new CountDownLatch(1);
        private final CountDownLatch blockedRequest = new CountDownLatch(1);
        private final AtomicInteger tokenRequests = new AtomicInteger();
        private final AtomicInteger profileRequests = new AtomicInteger();
        private volatile Boundary blockedBoundary;
        private volatile Boundary failureBoundary;
        private volatile int failureStatus = 200;
        private volatile String failureBody;

        private TransportServer() throws IOException {
            httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            httpServer.setExecutor(executorService);
            httpServer.createContext("/", this::respond);
            httpServer.start();
        }

        private String base() {
            return "http://127.0.0.1:" + httpServer.getAddress().getPort();
        }

        private void respond(HttpExchange exchange) throws IOException {
            try {
                exchange.getRequestBody().readAllBytes();
                Boundary boundary =
                        "/token".equals(exchange.getRequestURI().getPath()) ? Boundary.TOKEN : Boundary.PROFILE;
                if (boundary == Boundary.TOKEN) {
                    tokenRequests.incrementAndGet();
                } else {
                    profileRequests.incrementAndGet();
                }
                if (boundary == blockedBoundary) {
                    blockedRequest.countDown();
                    try {
                        release.await(10, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                String response = boundary == failureBoundary
                        ? failureBody
                        : boundary == Boundary.TOKEN
                                ? "{\"access_token\":\"" + TOKEN + "\",\"token_type\":\"Bearer\"}"
                                : "{\"sub\":\"subject\"}";
                byte[] body = response.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(boundary == failureBoundary ? failureStatus : 200, body.length);
                try (OutputStream outputStream = exchange.getResponseBody()) {
                    outputStream.write(body);
                }
            } finally {
                exchange.close();
            }
        }

        @Override
        public void close() throws InterruptedException {
            release.countDown();
            httpServer.stop(0);
            executorService.shutdownNow();
            assertTrue(executorService.awaitTermination(5, TimeUnit.SECONDS), "서버 실행기가 종료되어야 한다");
        }
    }

    /** 루트 appender를 테스트 동안만 연결하며 원래 로그 레벨과 appender 상태를 복원한다. */
    private static final class LogCapture implements AutoCloseable {
        private final Logger logger = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        private final Level previousLevel = logger.getLevel();
        private final ListAppender<ILoggingEvent> listAppender = new ListAppender<>();

        private LogCapture() {
            listAppender.start();
            logger.addAppender(listAppender);
            logger.setLevel(Level.TRACE);
        }

        private String text() {
            StringBuilder diagnostic = new StringBuilder();
            for (ILoggingEvent event : listAppender.list) {
                diagnostic.append(event.getFormattedMessage());
                if (event.getThrowableProxy() != null) {
                    diagnostic.append(
                            ch.qos.logback.classic.spi.ThrowableProxyUtil.asString(event.getThrowableProxy()));
                }
            }
            return diagnostic.toString();
        }

        @Override
        public void close() {
            logger.detachAppender(listAppender);
            logger.setLevel(previousLevel);
            listAppender.stop();
        }
    }
}
