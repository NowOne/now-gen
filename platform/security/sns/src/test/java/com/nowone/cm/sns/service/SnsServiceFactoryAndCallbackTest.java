package com.nowone.cm.sns.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jwt.JWT;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.openid.connect.sdk.token.OIDCTokens;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.impl.FacebookOauthSnsAuthService;
import com.nowone.cm.sns.service.impl.GithubOauthSnsAuthService;
import com.nowone.cm.sns.service.impl.GoogleOIDCSnsAuthService;
import com.nowone.cm.sns.service.impl.GoogleOauthSnsAuthService;
import com.nowone.cm.sns.service.impl.KakaoOauthSnsAuthService;
import com.nowone.cm.sns.service.impl.LinkedInOauthSnsAuthService;
import com.nowone.cm.sns.service.impl.NaverOauthSnsAuthService;
import com.nowone.cm.util.UrlUtil;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 등록소 호환 계약과 두 인증 프로토콜의 callback 조립을 외부 요청 없이 확인한다. */
class SnsServiceFactoryAndCallbackTest {
    /** 같은 구글 프로필의 표시값과 원본 맵은 한 번 읽은 클레임에서 나오고 제공자명과 토큰을 보존한다. */
    @Test
    void googleProfileReadsClaimsOnce() throws Exception {
        class GoogleProfile extends GoogleOIDCSnsAuthService {
            GoogleProfile() {
                super("client", "secret", "http://localhost/result");
            }

            SnsUserInfo profile(OIDCTokens tokens) throws Exception {
                return getSnsUserInfo(tokens);
            }
        }
        OIDCTokens tokens = mock();
        JWT jwt = mock();
        when(tokens.getIDToken()).thenReturn(jwt);
        when(tokens.getIDTokenString()).thenReturn("sample");
        when(jwt.getJWTClaimsSet())
                .thenReturn(new JWTClaimsSet.Builder()
                        .subject("member")
                        .claim("email", "user@example.test")
                        .claim("name", "Member")
                        .build());

        SnsUserInfo user = new GoogleProfile().profile(tokens);
        assertEquals("google", user.getAlkSite());
        assertEquals("member", user.getSubject());
        assertEquals("user@example.test", user.getEmail());
        assertEquals("Member", user.getName());
        assertEquals("Member", user.getInfoMap().get("name"));
        assertEquals("sample", user.getTokenInfo().get("token"));
        verify(jwt).getJWTClaimsSet();
    }

    /** 제공자별 쿼리 순서, 범위와 콜백 인코딩이 바뀌지 않도록 네트워크 요청 전 원문을 비교한다. */
    @Test
    void preservesProviderQueryOrderAndScope() {
        String prefix = "http://localhost/result";
        for (OauthSnsAuthService service : defaultProviders(prefix)) {
            String site = service.getSnsSite();
            String callback = "&redirect_uri=" + UrlUtil.encode(prefix + "/" + site);
            String state = "&state=sample";
            String expected = switch (site) {
                case "kakao", "naver" -> state + callback;
                case "google" -> state + callback + "&scope=" + UrlUtil.encode("openid email");
                case "facebook" -> callback + state;
                case "LinkedIn" -> callback + state + "&scope=r_liteprofile";
                case "github" -> "&scope=read:user" + state + callback;
                default -> throw new AssertionError(site);
            };
            assertEquals(
                    "response_type=code&client_id=client" + expected,
                    URI.create(service.getAuthUrl("sample", "nonce")).getRawQuery(),
                    site);
        }
    }

    @Test
    void lastRegistrationWinsAndInfoIsImmutableSnapshot() {
        SnsServiceFactory snsServiceFactory = new SnsServiceFactory();
        GoogleOauthSnsAuthService first = new GoogleOauthSnsAuthService("first", "secret", "http://localhost/result");
        GoogleOauthSnsAuthService last = new GoogleOauthSnsAuthService("last", "secret", "http://localhost/result");
        snsServiceFactory.put(first);
        List<String> snapshot = snsServiceFactory.getInfo();
        snsServiceFactory.put(last);
        snsServiceFactory.put(new LinkedInOauthSnsAuthService("linkedin", "secret", "http://localhost/result"));
        assertSame(last, snsServiceFactory.get("google"));
        assertEquals(List.of("google"), snapshot);
        assertEquals(Set.of("google", "LinkedIn"), Set.copyOf(snsServiceFactory.getInfo()));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("unsupported"));
        assertThrows(
                UnsupportedOperationException.class,
                () -> snsServiceFactory.getInfo().clear());
    }

    @Test
    void unsupportedSiteKeepsExistingErrorAndSiteCaseSensitivity() {
        SnsServiceFactory snsServiceFactory = new SnsServiceFactory();
        snsServiceFactory.put(new LinkedInOauthSnsAuthService("client", "secret", "http://localhost/result"));
        assertEquals("LinkedIn", snsServiceFactory.get("LinkedIn").getSnsSite());
        CmException failure = assertThrows(CmException.class, () -> snsServiceFactory.get("linkedin"));
        assertEquals(CmErrorCode.SNS_SITE_NOT_SUPPORTED.getErrorId(), failure.getErrorId());
        assertArrayEquals(new String[] {"linkedin"}, failure.getMsgArgs());
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://localhost/cm/sns/result", "http://localhost/cm/sns/result/"})
    void everyOauthCallbackAddsExactlyOneMissingSeparator(String prefix) {
        // 기존 slash prefix는 바꾸지 않고 누락된 끝 slash만 보완한다.
        for (OauthSnsAuthService service : defaultProviders(prefix)) {
            Map<String, String> query =
                    UrlUtil.queryStringToMap(URI.create(service.getAuthUrl("fixture-state", "fixture-nonce"))
                            .getRawQuery());
            assertEquals("http://localhost/cm/sns/result/" + service.getSnsSite(), query.get("redirect_uri"));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://localhost/cm/sns/result", "http://localhost/cm/sns/result/"})
    void oauthAndOidcUseSameCallbackRuleWithoutDiscovery(String prefix) {
        // OIDC 보호 훅만 관찰하여 생성자/콜백 검증이 discovery를 호출하지 않게 한다.
        class CallbackGoogleOidc extends GoogleOIDCSnsAuthService {
            CallbackGoogleOidc() {
                super("client", "secret", prefix);
            }

            /** callback 조립만 공개하는 테스트 전용 관찰점. 인증 초기화는 수행하지 않는다. */
            String callback() {
                return getRedirectUri();
            }
        }
        GoogleOauthSnsAuthService oauth = new GoogleOauthSnsAuthService("client", "secret", prefix);
        String oauthCallback = UrlUtil.queryStringToMap(
                        URI.create(oauth.getAuthUrl("state", "nonce")).getRawQuery())
                .get("redirect_uri");
        assertEquals(new CallbackGoogleOidc().callback(), oauthCallback);
    }

    @Test
    void everyProviderAcceptsOptionsWithoutChangingExistingSiteOrScope() {
        SnsAuthOptions snsAuthOptions = new SnsAuthOptions(321, 654, Set.of(JWSAlgorithm.RS256));
        List<OauthSnsAuthService> configured = List.of(
                new GoogleOauthSnsAuthService("client", "secret", "http://localhost/result", snsAuthOptions),
                new NaverOauthSnsAuthService("client", "secret", "http://localhost/result", snsAuthOptions),
                new KakaoOauthSnsAuthService("client", "secret", "http://localhost/result", snsAuthOptions),
                new FacebookOauthSnsAuthService("client", "secret", "http://localhost/result", snsAuthOptions),
                new GithubOauthSnsAuthService("client", "secret", "http://localhost/result", snsAuthOptions),
                new LinkedInOauthSnsAuthService("client", "secret", "http://localhost/result", snsAuthOptions));
        List<OauthSnsAuthService> defaults = defaultProviders("http://localhost/result");
        for (int index = 0; index < defaults.size(); index++) {
            assertEquals(defaults.get(index).getSnsSite(), configured.get(index).getSnsSite());
            assertEquals(
                    defaults.get(index).getAuthUrl("state", "nonce"),
                    configured.get(index).getAuthUrl("state", "nonce"));
        }
    }

    @Test
    void optionsOverloadsAreForwardedRatherThanSilentlyIgnored() {
        // 모든 새 public 오버로드가 공통 옵션 검증까지 위임하는지 null 계약으로 확인한다.
        String endpoint = "http://localhost/fixture";
        List<Executable> constructors = List.of(
                () -> new GoogleOauthSnsAuthService("client", "secret", endpoint, (SnsAuthOptions) null),
                () -> new NaverOauthSnsAuthService("client", "secret", endpoint, (SnsAuthOptions) null),
                () -> new KakaoOauthSnsAuthService("client", "secret", endpoint, (SnsAuthOptions) null),
                () -> new FacebookOauthSnsAuthService("client", "secret", endpoint, (SnsAuthOptions) null),
                () -> new GithubOauthSnsAuthService("client", "secret", endpoint, (SnsAuthOptions) null),
                () -> new LinkedInOauthSnsAuthService("client", "secret", endpoint, (SnsAuthOptions) null),
                () -> new GoogleOauthSnsAuthService("client", "secret", endpoint, endpoint, endpoint, endpoint, null),
                () -> new NaverOauthSnsAuthService("client", "secret", endpoint, endpoint, endpoint, endpoint, null),
                () -> new KakaoOauthSnsAuthService("client", "secret", endpoint, endpoint, endpoint, endpoint, null),
                () -> new FacebookOauthSnsAuthService("client", "secret", endpoint, endpoint, endpoint, endpoint, null),
                () -> new LinkedInOauthSnsAuthService(
                        "client", "secret", endpoint, endpoint, endpoint, endpoint, null));
        for (Executable constructor : constructors) {
            assertThrows(NullPointerException.class, constructor);
        }
    }

    /** 기존 공개 생성자를 그대로 호출하여 site 문자열과 기존 scope가 바뀌지 않았음을 비교한다. */
    private static List<OauthSnsAuthService> defaultProviders(String prefix) {
        return List.of(
                new GoogleOauthSnsAuthService("client", "secret", prefix),
                new NaverOauthSnsAuthService("client", "secret", prefix),
                new KakaoOauthSnsAuthService("client", "secret", prefix),
                new FacebookOauthSnsAuthService("client", "secret", prefix),
                new GithubOauthSnsAuthService("client", "secret", prefix),
                new LinkedInOauthSnsAuthService("client", "secret", prefix));
    }
}
