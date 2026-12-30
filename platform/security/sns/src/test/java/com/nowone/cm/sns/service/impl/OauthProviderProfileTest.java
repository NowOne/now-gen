package com.nowone.cm.sns.service.impl;

import static org.junit.jupiter.api.Assertions.*;

import com.nimbusds.oauth2.sdk.token.Tokens;
import com.nimbusds.openid.connect.sdk.claims.UserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.sns.service.abst.AbstractOauthSnsAuthService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * 공용 snsUserInfo 경계를 로컬 HTTP 서버로 호출한다. 토큰 응답과 프로필 JSON은 실제
 * Nimbus 전송·토큰 파서를 통과하며 외부 계정, 토큰 대역 또는 private reflection을 사용하지 않는다.
 */
class OauthProviderProfileTest {
    private enum Provider {
        GOOGLE("google"),
        NAVER("naver"),
        KAKAO("kakao"),
        GITHUB("github"),
        FACEBOOK("facebook"),
        LINKEDIN("LinkedIn");

        private final String site;

        Provider(String site) {
            this.site = site;
        }

        /** 각 공급자의 실제 식별자 위치와 선택 필드를 가진 JSON을 만든다. */
        String profile(String id, boolean optionalData) {
            String fields = optionalData ? ",\"email\":\"person@example.test\",\"name\":\"테스트 이름\"" : "";
            return switch (this) {
                case GOOGLE -> "{\"sub\":" + id + fields + "}";
                case NAVER -> "{\"resultcode\":\"00\",\"response\":{\"id\":" + id + fields + "}}";
                case KAKAO ->
                    "{\"id\":" + id
                            + (optionalData
                                    ? ",\"kakao_account\":{\"email\":\"person@example.test\","
                                            + "\"profile\":{\"nickname\":\"테스트 이름\"}}"
                                    : "")
                            + "}";
                default -> "{\"id\":" + id + fields + "}";
            };
        }
    }

    @ParameterizedTest
    @EnumSource(Provider.class)
    void providerProfilesUseContractIdAndOptionalData(Provider provider) throws Exception {
        // sub가 없는 일반 OAuth 공급자도 원본 계약의 id로 성공해야 한다.
        try (ProfileServer profileServer = new ProfileServer()) {
            profileServer.profile = provider.profile("\"stable-id\"", true);
            SnsUserInfo info = service(provider, profileServer).snsUserInfo("fixture-code", "fixture-state", null);
            assertEquals(provider.site, info.getAlkSite());
            assertEquals("stable-id", info.getSubject());
            assertEquals("person@example.test", info.getEmail());
            assertEquals("테스트 이름", info.getName());
            assertEquals("fixture-access-token", info.getTokenInfo().get("access_token"));
            assertEquals("Bearer fixture-access-token", profileServer.authorization);
            assertEquals(1, profileServer.tokenRequests);
            if (provider == Provider.GITHUB) {
                assertEquals("now-msa-sns", profileServer.userAgent);
            }
            if (provider == Provider.FACEBOOK) {
                assertTrue(profileServer.profileUri.getRawQuery().contains("fields=id%2Cname%2Cemail"));
            }
            if (provider == Provider.KAKAO) {
                assertTrue(info.getInfoMap().containsKey("profile"));
                assertFalse(info.getInfoMap().containsKey("kakao_account"));
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Provider.class)
    void missingOptionalDataRemainsNull(Provider provider) throws Exception {
        // 이메일·이름·Kakao 중첩 계정이 없는 응답은 가짜 문자열 없이 허용한다.
        try (ProfileServer profileServer = new ProfileServer()) {
            profileServer.profile = provider.profile("\"minimal-id\"", false) + "\n";
            SnsUserInfo info = service(provider, profileServer).snsUserInfo("code", "state", null);
            assertEquals("minimal-id", info.getSubject());
            assertNull(info.getName());
            assertNull(info.getEmail());
        }
    }

    @ParameterizedTest
    @EnumSource(Provider.class)
    void invalidIdentifierTypesFailClosed(Provider provider) throws Exception {
        // 부울·객체·배열·소수·null·공백은 모두 ID가 아니다. 문자열화해서는 안 된다.
        try (ProfileServer profileServer = new ProfileServer()) {
            AbstractOauthSnsAuthService service = service(provider, profileServer);
            for (String id : List.of("null", "true", "{}", "[]", "1.5", "1.0", "1e2", "\"\"", "\"  \"")) {
                profileServer.profile = provider.profile(id, false);
                assertProfileFailure(service);
            }
            profileServer.profile = provider == Provider.NAVER ? "{\"resultcode\":\"00\",\"response\":{}}" : "{}";
            assertProfileFailure(service);
        }
    }

    @ParameterizedTest
    @EnumSource(value = Provider.class, names = "GOOGLE", mode = EnumSource.Mode.EXCLUDE)
    void integerIdentifiersPreserveAllDigits(Provider provider) throws Exception {
        // IEEE-754 안전 정수와 long 범위를 각각 넘는 값을 HTTP JSON에서 직접 파싱한다.
        try (ProfileServer profileServer = new ProfileServer()) {
            AbstractOauthSnsAuthService service = service(provider, profileServer);
            for (String id : List.of("9007199254740993", "9223372036854775808", "123456789012345678901234567890")) {
                profileServer.profile = provider.profile(id, false);
                assertEquals(id, service.snsUserInfo("code", "state", null).getSubject());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Provider.class)
    void malformedJsonAndRemoteFailuresAreSanitized(Provider provider) throws Exception {
        try (ProfileServer profileServer = new ProfileServer()) {
            AbstractOauthSnsAuthService service = service(provider, profileServer);
            // 파서 및 원격 오류 메시지에 들어간 민감값이 예외 체인으로 유출되지 않는다.
            for (String json : List.of(
                    "{\"secret-sensitive-value\":",
                    "[]",
                    "{\"error\":\"denied\",\"error_description\":\"secret-sensitive-value\"}")) {
                profileServer.profile = json;
                assertSanitized(assertProfileFailure(service));
            }
            profileServer.profileStatus = 403;
            profileServer.profile = "{\"message\":\"secret-sensitive-value\"}";
            assertSanitized(assertProfileFailure(service));
        }
    }

    @Test
    void naverRequiresSuccessfulResultAndNestedId() throws Exception {
        try (ProfileServer profileServer = new ProfileServer()) {
            AbstractOauthSnsAuthService service = service(Provider.NAVER, profileServer);
            for (String json : List.of(
                    "{\"resultcode\":\"99\",\"message\":\"secret-sensitive-value\",\"response\":{\"id\":\"id\"}}",
                    "{\"response\":{\"id\":\"id\"}}",
                    "{\"resultcode\":0,\"response\":{\"id\":\"id\"}}",
                    "{\"resultcode\":\"00\",\"response\":null}",
                    "{\"resultcode\":\"00\",\"response\":[]}")) {
                profileServer.profile = json;
                assertSanitized(assertProfileFailure(service));
            }
        }
    }

    @Test
    void kakaoOptionalAccountAndProfileTypesDoNotInventText() throws Exception {
        try (ProfileServer profileServer = new ProfileServer()) {
            AbstractOauthSnsAuthService service = service(Provider.KAKAO, profileServer);
            for (String account :
                    List.of("null", "[]", "true", "{\"email\":false,\"name\":{},\"profile\":{\"nickname\":42}}")) {
                profileServer.profile = "{\"id\":42,\"kakao_account\":" + account + "}";
                SnsUserInfo info = service.snsUserInfo("code", "state", null);
                assertEquals("42", info.getSubject());
                assertNull(info.getName());
                assertNull(info.getEmail());
            }
            profileServer.profile =
                    "{\"id\":42,\"kakao_account\":{\"name\":\"실명\"," + "\"profile\":{\"nickname\":\"별명\"}}}";
            assertEquals("실명", service.snsUserInfo("code", "state", null).getName());
        }
    }

    @Test
    void googleRequiresStringSubjectAndHasWorkingDefaultEndpoint() throws Exception {
        class DefaultGoogle extends GoogleOauthSnsAuthService {
            DefaultGoogle() {
                super("client", "secret", "http://localhost/callback/");
            }

            /** 보호 확장점을 통해 기본 설정만 관찰하며 네트워크는 호출하지 않는다. */
            URI profileEndpoint() {
                return getUserInfoEndpointURI();
            }
        }
        assertEquals(
                URI.create("https://openidconnect.googleapis.com/v1/userinfo"), new DefaultGoogle().profileEndpoint());
        try (ProfileServer profileServer = new ProfileServer()) {
            profileServer.profile = "{\"sub\":42}";
            assertProfileFailure(service(Provider.GOOGLE, profileServer));
        }
    }

    @Test
    void legacySubjectOverrideRemainsInDefaultBridge() throws Exception {
        try (ProfileServer profileServer = new ProfileServer()) {
            class LegacyService extends AbstractOauthSnsAuthService {
                private int conversions;

                LegacyService() {
                    super(
                            "client",
                            "secret",
                            profileServer.base() + "/authorize",
                            profileServer.base() + "/token",
                            profileServer.base() + "/profile",
                            "http://localhost/callback/");
                }

                @Override
                public String getSnsSite() {
                    return "custom";
                }

                @Override
                public String getAuthUrl(String state, String nonce) {
                    return getAuthUrl();
                }

                /** 기존 보호 훅만 구현한 외부 서비스가 기본 raw 브리지에서 호출되는지 확인한다. */
                @Override
                protected SnsUserInfo convertToUserInfo(Tokens tokens, UserInfo userInfo) {
                    conversions++;
                    return new SnsUserInfo(
                            getSnsSite(),
                            tokens.toJSONObject(),
                            "legacy-" + userInfo.getSubject().getValue());
                }
            }
            LegacyService legacyService = new LegacyService();
            profileServer.profile = "{\"sub\":\"subject\"}";
            assertEquals(
                    "legacy-subject",
                    legacyService.snsUserInfo("code", "state", null).getSubject());
            assertEquals(1, legacyService.conversions);
            profileServer.profile = "{\"id\":\"not-sub\"}";
            assertProfileFailure(legacyService);
            assertEquals(1, legacyService.conversions);
        }
    }

    @ParameterizedTest
    @EnumSource(
            value = Provider.class,
            names = {"GOOGLE", "KAKAO", "NAVER"})
    void builtinSubclassLegacyOverrideIsCalledOnceAfterRawValidation(Provider provider) throws Exception {
        // 기존 built-in 상속 서비스의 UserInfo override가 무시되지 않아야 한다.
        // Naver/Kakao는 실제 raw 필수 id도 포함하며 원래 sub와 공급자 id를 구별한다.
        try (ProfileServer profileServer = new ProfileServer()) {
            AtomicInteger conversions = new AtomicInteger();
            AbstractOauthSnsAuthService service = legacyBuiltinService(provider, profileServer, conversions);
            profileServer.profile = withLegacySubject(provider, provider.profile("\"stable-id\"", true));
            SnsUserInfo info = service.snsUserInfo("code", "state", null);
            assertEquals("custom-stable-id", info.getSubject());
            assertEquals(1, conversions.get());
            assertEquals("person@example.test", info.getEmail());
            assertEquals("테스트 이름", info.getName());
        }
    }

    @ParameterizedTest
    @EnumSource(Provider.class)
    void legacySubjectDoesNotReplaceProviderIdentifier(Provider provider) throws Exception {
        // legacy 기본 구현도 공급자 정규화를 재사용해야 하며 synthetic sub로 ID를 바꾸면 안 된다.
        try (ProfileServer profileServer = new ProfileServer()) {
            profileServer.profile = withLegacySubject(provider, provider.profile("\"stable-id\"", true));
            assertEquals(
                    "stable-id",
                    service(provider, profileServer)
                            .snsUserInfo("code", "state", null)
                            .getSubject());
        }
    }

    @ParameterizedTest
    @EnumSource(
            value = Provider.class,
            names = {"GOOGLE", "KAKAO", "NAVER"})
    void legacyOverrideCannotBypassMalformedProviderContract(Provider provider) throws Exception {
        // 유효 sub만 추가하여 잘못된 raw ID나 Naver 실패 응답을 성공으로 우회할 수 없다.
        try (ProfileServer profileServer = new ProfileServer()) {
            AtomicInteger conversions = new AtomicInteger();
            AbstractOauthSnsAuthService service = legacyBuiltinService(provider, profileServer, conversions);
            for (String id : List.of("null", "true", "{}", "1.5")) {
                profileServer.profile = withLegacySubject(provider, provider.profile(id, false));
                assertProfileFailure(service);
            }
            if (provider == Provider.NAVER) {
                profileServer.profile =
                        "{\"sub\":\"legacy-sub\",\"resultcode\":\"99\"," + "\"response\":{\"id\":\"stable-id\"}}";
                assertProfileFailure(service);
            }
            assertEquals(0, conversions.get());
        }
    }

    /** Google의 실제 sub는 유지하고 일반 공급자의 원본 JSON에 기존지원 sub만 추가한다. */
    private static String withLegacySubject(Provider provider, String profile) {
        return provider == Provider.GOOGLE ? profile : "{\"sub\":\"legacy-sub\"," + profile.substring(1);
    }

    /** 세 공급자의 기존 protected override만 사용하며 별도 런타임 탐지나 reflection은 없다. */
    private static AbstractOauthSnsAuthService legacyBuiltinService(
            Provider provider, ProfileServer profileServer, AtomicInteger conversions) {
        String base = profileServer.base();
        return switch (provider) {
            case GOOGLE ->
                new GoogleOauthSnsAuthService(
                        "client",
                        "secret",
                        base + "/authorize",
                        base + "/token",
                        base + "/profile",
                        base + "/callback/") {
                    @Override
                    protected SnsUserInfo convertToUserInfo(Tokens tokens, UserInfo userInfo) {
                        assertEquals("stable-id", userInfo.getSubject().getValue());
                        return customizedLegacyResult(super.convertToUserInfo(tokens, userInfo), conversions);
                    }
                };
            case KAKAO ->
                new KakaoOauthSnsAuthService(
                        "client",
                        "secret",
                        base + "/authorize",
                        base + "/token",
                        base + "/profile",
                        base + "/callback/") {
                    @Override
                    protected SnsUserInfo convertToUserInfo(Tokens tokens, UserInfo userInfo) {
                        assertEquals("legacy-sub", userInfo.getSubject().getValue());
                        return customizedLegacyResult(super.convertToUserInfo(tokens, userInfo), conversions);
                    }
                };
            case NAVER ->
                new NaverOauthSnsAuthService(
                        "client",
                        "secret",
                        base + "/authorize",
                        base + "/token",
                        base + "/profile",
                        base + "/callback/") {
                    @Override
                    protected SnsUserInfo convertToUserInfo(Tokens tokens, UserInfo userInfo) {
                        assertEquals("legacy-sub", userInfo.getSubject().getValue());
                        return customizedLegacyResult(super.convertToUserInfo(tokens, userInfo), conversions);
                    }
                };
            default -> throw new IllegalArgumentException("Unsupported legacy fixture provider");
        };
    }

    /** super의 정규화 결과는 보존하면서 반환값 변경과 정확히 한 번의 legacy 호출을 관찰한다. */
    private static SnsUserInfo customizedLegacyResult(SnsUserInfo normalized, AtomicInteger conversions) {
        conversions.incrementAndGet();
        return new SnsUserInfo(
                normalized.getAlkSite(),
                normalized.getTokenInfo(),
                "custom-" + normalized.getSubject(),
                normalized.getEmail(),
                normalized.getName(),
                normalized.getInfoMap());
    }

    /** 변환 경계에서 SNS_FAILED와 원인 1회 보존을 확인한다. */
    private static CmException assertProfileFailure(AbstractOauthSnsAuthService service) {
        CmException failure = assertThrows(CmException.class, () -> service.snsUserInfo("code", "state", null));
        assertEquals(CmErrorCode.SNS_FAILED.getErrorId(), failure.getErrorId());
        assertNotNull(failure.getCause());
        assertFalse(failure.getCause() instanceof CmException);
        assertNull(failure.getCause().getCause());
        return failure;
    }

    /** 원격 JSON 및 오류 설명의 원문은 예외 메시지 체인에도 복사하지 않는다. */
    private static void assertSanitized(Throwable failure) {
        for (Throwable current = failure; current != null; current = current.getCause()) {
            assertFalse(String.valueOf(current.getMessage()).contains("secret-sensitive-value"));
        }
    }

    /** 기존 공개 생성자와 보호 endpoint 훅만으로 모든 공급자를 로컬 서버에 연결한다. */
    private static AbstractOauthSnsAuthService service(Provider provider, ProfileServer profileServer) {
        String base = profileServer.base();
        return switch (provider) {
            case GOOGLE ->
                new GoogleOauthSnsAuthService(
                        "client",
                        "secret",
                        base + "/authorize",
                        base + "/token",
                        base + "/profile",
                        base + "/callback/");
            case NAVER ->
                new NaverOauthSnsAuthService(
                        "client",
                        "secret",
                        base + "/authorize",
                        base + "/token",
                        base + "/profile",
                        base + "/callback/");
            case KAKAO ->
                new KakaoOauthSnsAuthService(
                        "client",
                        "secret",
                        base + "/authorize",
                        base + "/token",
                        base + "/profile",
                        base + "/callback/");
            case FACEBOOK ->
                new FacebookOauthSnsAuthService(
                        "client",
                        "secret",
                        base + "/authorize",
                        base + "/token",
                        base + "/profile",
                        base + "/callback/");
            case LINKEDIN ->
                new LinkedInOauthSnsAuthService(
                        "client",
                        "secret",
                        base + "/authorize",
                        base + "/token",
                        base + "/profile",
                        base + "/callback/");
            case GITHUB ->
                new GithubOauthSnsAuthService("client", "secret", base + "/callback/") {
                    @Override
                    protected String getTokenUrl() {
                        return base + "/token";
                    }

                    @Override
                    protected String getUserInfoUrl() {
                        return base + "/profile";
                    }
                };
        };
    }

    /** 이 테스트만 소유하는 HTTP fixture. 토큰 교환과 프로필 조회의 실제 요청을 기록한다. */
    private static final class ProfileServer implements AutoCloseable {
        private final HttpServer httpServer;
        private volatile String profile = "{}";
        private volatile int profileStatus = 200;
        private volatile String authorization;
        private volatile String userAgent;
        private volatile URI profileUri;
        private volatile int tokenRequests;

        private ProfileServer() throws IOException {
            httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            httpServer.createContext("/", this::respond);
            httpServer.start();
        }

        private String base() {
            return "http://127.0.0.1:" + httpServer.getAddress().getPort();
        }

        private void respond(HttpExchange exchange) throws IOException {
            exchange.getRequestBody().readAllBytes();
            boolean token = "/token".equals(exchange.getRequestURI().getPath());
            String response;
            if (token) {
                tokenRequests++;
                response = "{\"access_token\":\"fixture-access-token\",\"token_type\":\"Bearer\"}";
            } else {
                authorization = exchange.getRequestHeaders().getFirst("Authorization");
                userAgent = exchange.getRequestHeaders().getFirst("User-Agent");
                profileUri = exchange.getRequestURI();
                response = profile;
            }
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(token ? 200 : profileStatus, body.length);
            try (OutputStream outputStream = exchange.getResponseBody()) {
                outputStream.write(body);
            }
        }

        @Override
        public void close() {
            httpServer.stop(0);
        }
    }
}
