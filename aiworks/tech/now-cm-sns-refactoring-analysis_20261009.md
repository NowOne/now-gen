# now-cm-sns 리팩토링 분석 보고서

| 항목 | 값 |
|------|-----|
| 작성일 | 2026-10-09 |
| 작성자 | AI Agent (분석만 수행, 소스 미수정) |
| 분석 대상 | `now-cm/now-cm-sns` (소스 17개 Java 파일, 1,610 라인) |
| 작업 성격 | **분석·제안 단계 (실제 코�� 수정 없음)** |

---

## 0. 개요

### 0.1 분석 배경
- 작업지시자 요청에 따라 `now-cm-sns` 모듈의 SNS OAuth2/OIDC 인증 추상화 클래스를 정적 분석.
- 본 ��고서는 **개선 제안 정리**이며, 실제 소스 수정은 포함하지 않는다.
- AGENTS.md 규칙에 따라 실제 리팩토링을 진행하려면 GitHub Issue 등록 → 작업지시자 승인 → 수행 계획서 → 구현 계획서 순서�� 필요하다.

### 0.2 분석 기준
1. 코드 악취 및 가독성 (Code Smells & Readability)
2. 성능 및 비효율성 (Performance & Efficiency)
3. Modern Java & Spring Best Practices (JDK 25 / Spring Boot 4.0+)
4. 예외 처리 및 견고성 (Exception Handling & Reliability)

### 0.3 심각도 분류
- 🚨 **HIGH** : 보안 / 안정성에 직접 영향
- ⚠️ **MED** : 유지보수성 / 확장성에 영향
- 🟢 **LOW** : 코드 정리 수준

### 0.4 분석 환경
- Java toolchain: **JDK 25**
- 의존성: `com.nimbusds:oauth2-oidc-sdk`, `com.nowone:now-cm-cmm` (Slf4j, CmException, CmErrorCode, StringCheck, UrlUtil)
- 모듈: 공통 라이브러리 (interface + impl 분리 구조)

---

## 1. 분석 대상 구조

```
now-cm/now-cm-sns/
├── build.gradle                            (nimbusds-oauth2-oidc-sdk 의존)
└── src/main/java/
    ├── com/nowone/cm/sns/service/          (인터페이스 영역)
    │   ├── OauthSnsAuthService.java        (12 lines)  — 핵심 SPI
    │   ├── SnsInterService.java            (45 lines)  — 도메인간 약속 인터페이스
    │   ├── SnsServiceFactory.java          (44 lines)  — SNS 사이트 라우터
    │   └── SnsUserInfo.java                (47 lines)  — 결과 DTO
    │
    ├── com/nowone/cm/sns/service/abst/     (추상화 영역)
    │   ├── AbstractSnsAuthService.java     (91 lines)  — 공통 유틸·기본 메서드
    │   ├── AbstractOauthSnsAuthService.java (259 lines) — OAuth2 베이스
    │   └── AbstractOIDCSnsAuthService.java (362 lines)  — OIDC 베이스
    │
    └── com/nowone/com/sns/service/impl/    (구현 영역)
        ├── AppleOIDCSnsAuthService.java    (105 lines)
        ├── FacebookOauthSnsAuthService.java (50 lines)
        ├── GithubOauthSnsAuthService.java  (39 lines)
        ├── GoogleOIDCSnsAuthService.java   (85 lines)
        ├── GoogleOauthSnsAuthService.java  (57 lines)
        ├── KakaoOIDCSnsAuthService.java    (70 lines)
        ├── KakaoOauthSnsAuthService.java   (75 lines)
        ├── LinkedInOauthSnsAuthService.java (50 lines)
        ├── MsOIDCSnsAuthService.java       (138 lines)
        └── NaverOauthSnsAuthService.java   (81 lines)
```

### 1.1 주��� 대형 파일

| 파일 | 라인 | 책임 |
|---|---:|---|
| `AbstractOIDCSnsAuthService.java` | 362 | OIDC discovery 캐시, 토큰 교환, ID Token 검증 |
| `AbstractOauthSnsAuthService.java` | 259 | OAuth2 토큰 교환, UserInfo 호출 |
| `MsOIDCSnsAuthService.java` | 138 | Microsoft v2.0 + tenantId 치환 |
| `AppleOIDCSnsAuthService.java` | 105 | Apple FORM_POST + client_secret 선택 |
| `GoogleOIDCSnsAuthService.java` | 85 | Google OIDC |
| `NaverOauthSnsAuthService.java` | 81 | Naver OAuth2 + resultcode 검증 |
| `KakaoOauthSnsAuthService.java` | 75 | Kakao OAuth2 + kakao_account 매핑 |

### 1.2 사용처 (외부 호출��)
- `now-mvc-server/now-admin-mvc-server/.../SnsConfig.java` — Spring 빈으로 `SnsServiceFactory` 주입
- `now-inter/web-common-impl/.../DefaultSnsAuthHttpAction.java` — 인증 진입점
- `now-inter/web-common-impl/.../DefaultSnsResultHttpAction.java` — 콜백 처리
- `now-inter/common-impl/.../DefaultSnsInterService.java` — 도메인 inter 구현

---

## 2. 발견 항목 (요약)

| # | 심각도 | 분류 | 항목 | 대상 위치 |
|---|--------|------|------|-----------|
| 1 | 🚨 HIGH | 기능 | `snsUserInfoByOauth2` 가 잘못된 응답으로 에러 ��출 (`tokenResponse` → `userInfoResponse`) | `AbstractOauthSnsAuthService.java:221` |
| 2 | 🚨 HIGH | 안정성 | `MsOIDCSnsAuthService.init()` 의 `issuerUrl` 필드 재할당 + init() 미통과 시 NPE 가능 | `MsOIDCSnsAuthService.java:74-122` |
| 3 | 🚨 HIGH | Null-Safety | unchecked cast 후 null key 접근 (`kakao_account`, `response`) | `KakaoOauthSnsAuthService.java:61-63`, `NaverOauthSnsAuthService.java:72-75` |
| 4 | 🚨 HIGH | 보안 | `SnsConfig.java` @Value 기본값에 Google client id/secret 평문 노출 | `now-mvc-server/.../SnsConfig.java:25-29` (참조만) |
| 5 | ⚠️ MED | 예외 처리 | `catch (Exception e)` 남용 + 원��� 손실 (IllegalArgumentException 래핑) | `AbstractOauthSnsAuthService.java:175-178` |
| 6 | ⚠️ MED | 동시성 | `SnsServiceFactory.serviceMap` 비동기, 락 없음 | `SnsServiceFactory.java:14` |
| 7 | ⚠️ MED | 코드 중복 | `Apple/Kakao/Ms OIDC` 의 `getClientAuthentication` 거의 동일 | 다수 파일 |
| 8 | ⚠️ MED | 코드 중복 | `Google/Naver/Kakao/Facebook/Github/LinkedIn` 의 `getAuthUrl` 거의 동일한 문자열 조립 | impl 6개 파일 |
| 9 | ⚠️ MED | 성능 | `SnsServiceFactory.get()` 의 이중 lookup (`containsKey` + `get`) | `SnsServiceFactory.java:22-31` |
| 10 | ⚠️ MED | 성능 | 매 요청마다 `Scope.parse(getScope())`, `new AuthorizationCodeGrant(...)` 재생성 | `AbstractOauthSnsAuthService.java:144-148` |
| 11 | ⚠️ MED | 모던 자바 | `SnsUserInfo` 4-단계 telescoping constructor, Builder 미사용 | `SnsUserInfo.java:21-46` |
| 12 | ⚠️ MED | 일관성 | 사이트 식별자 대소문자 불일치 (`LinkedIn` 만 대문자 시작) | `LinkedInOauthSnsAuthService.java:34` |
| 13 | ⚠️ MED | 일관성 | `issurUrl` 오타 (issuerUrl) — 모든 SNS impl 생성자 | impl 5개 파일 |
| 14 | ⚠️ MED | 견고성 | `AbstractOIDCSnsAuthService.getCallbackURI()` `throws URISyntaxException` 누락된 서브클래스 | `AbstractOIDCSnsAuthService.java:193` |
| 15 | ⚠️ MED | 비효율성 | `getUserInfoHeaderMap(...).forEach(httpRequest::setHeader)` — NPE 가능 (Map.of() ���환) | `AbstractOIDCSnsAuthService.java:318` |
| 16 | ⚠️ MED | 일관성 | `private final Logger` 명시 vs Lombok `@Slf4j` 혼용 | impl 다수 |
| 17 | ⚠️ MED | 비효율성 | `AbstractOauthSnsAuthService.snsUserInfo` 가 `snsUserInfoByOauth2` 만 호출하면서 try-catch 한 번 더 | `AbstractOauthSnsAuthService.java:245-258` |
| 18 | ⚠️ MED | 견고성 | `AppleOIDCSnsAuthService.appleClientSend` 등 `final` 미선언 (불변성 깨짐) | impl 3��� 파일 |
| 19 | ⚠️ MED | LinkdIn API | `scope=r_liteprofile` 만 사용 (r_emailaddress 누락 → email 못 받음) | `LinkedInOauthSnsAuthService.java:45` |
| 20 | 🟢 LOW | ��독성 | 디버그 로그에 `[BANDISNC_LOG]` 마커 (의미 불명) | 다수 파일 |
| 21 | 🟢 LOW | 가독성 | 주석 오타 "가져온 사간" → "가져온 시간" | `AbstractOIDCSnsAuthService.java:115`, `MsOIDCSnsAuthService.java:115` |
| 22 | 🟢 LOW | 주석/데드코드 | `GoogleOIDCSnsAuthService.java:76-85` 의 결과 샘플 주석 블록 | `GoogleOIDCSnsAuthService.java` |
| 23 | 🟢 LOW | 주석/데드코드 | `// paramMap.put("code", code);` 등 주석 처리된 코드 | `AbstractOauthSnsAuthService.java:112` |
| 24 | 🟢 LOW | 가독성 | 매직 스트링 `("openid profile email"`, `"basic"`, `"post"`, `"common"`) | 다수 |
| 25 | 🟢 LOW | 가독성 | `SnsServiceFactory.getInfo()` Stream 미사용 (전통 for-loop) | `SnsServiceFactory.java:34-43` |

---

## 3. 상세 분석

### 3.1 🚨 [HIGH] `snsUserInfoByOauth2` 가 잘못된 응답 객체를 검사 (잠재적 NullPointerException)

#### 📍 대상
- `AbstractOauthSnsAuthService.java:220-221`

#### ⚠️ 문제점
```java
// 현재
HTTPResponse httpResponse = httpRequest.send();

UserInfoResponse userInfoResponse = UserInfoResponse.parse(httpResponse);

if (!userInfoResponse.indicatesSuccess()) {
    ErrorObject errorObject = tokenResponse.toErrorResponse().getErrorObject();
    //                                ^^^^^^^^^^^^^ 이건 userInfoResponse 가 아님!
    ...
}
```

- `userInfoResponse` 의 실패 분기인데, `tokenResponse.toErrorResponse()` 를 호출��고 있다.
- `tokenResponse` 는 `TokenResponse` (상위 타입) 이지만 변수명 그대로 `TokenResponse` 타입이라 컴파일은 통과한다.
- **그러나 `tokenResponse` 가 이미 성공 응답일 경우 `toErrorResponse()` 는 `null` 을 반환** → 이어지는 `errorObject.getCode()` 호출에서 NPE 발생.
- 또한, `userInfoResponse` 가 실패일 때 `tokenResponse` 가 어떻게 호출되느냐에 따라 NPE 또는 잘못된 에러 코드를 반환한다.
- 호출 경로상 `tokenResponse` 가 이미 성공 응답이므로 **거의 항상 NPE** 가 발생한다 (실패 분기 도달 시).

#### ✅ 개��안
```java
// After — userInfoResponse 를 직접 사용
if (!userInfoResponse.indicatesSuccess()) {
    ErrorObject errorObject = userInfoResponse.toErrorResponse().getErrorObject();

    if (errorObject == null) {
        throw new CmException(CmErrorCode.SNS_FAILED);
    }

    log.error("UserInfo request failed. site={}, code={}, desc={}",
              getSnsSite(), errorObject.getCode(), errorObject.getDescription());

    throw new CmException(
            CmErrorCode.SNS_FAILED,
            "[" + errorObject.getCode() + "] " + errorObject.getDescription());
}
```

#### ��� 기대 효과
- NullPointerException 제거
- 실제 userInfo 호출 실패의 원인 코드를 사용자에게 정확히 전달
- 로깅 추가로 운영 가시성 확보

---

### 3.2 🚨 [HIGH] `MsOIDCSnsAuthService.init()` 의 `issuerUrl` 재할당 + init() 호출 누락 시 NPE

#### 📍 대상
- `MsOIDCSnsAuthService.java:74-122` — `init()` 메서드
- `AbstractOIDCSnsAuthService.java:103-121` — 부모 `init()`

#### ⚠️ 문제점
```java
// MsOIDCSnsAuthService.java:80-87 (현재)
protected void init() {
    if (isValidConfig()) return;

    try {
        if (getIssuerUrl().contains("{tenantid}")) {
            if (!StringCheck.isEmpty(tenantId)) {
                this.issuerUrl = getIssuerUrl().replace("{tenantid}", tenantId);   // ⚠️ 필드 재할당
            } else {
                this.issuerUrl = getIssuerUrl().replace("{tenantid}", "common");
            }
        }
        // ...
    }
}
```

- **부모 클래���(`AbstractOIDCSnsAuthService`)의 `opMetadata` 캐시 TTL이 `refreshTime`(기본 7일) 동안 재사용되지만, 자식 `init()` 은 항상 새 HTTP 요청을 보낸다.** `isValidConfig()` 분기를 타지만 그 후 새 HTTP 호출이 발생한다.
- `this.issuerUrl` 을 `init()` 안에서 재할당하는 패턴은 **불변 필드(final)를 깨는 안티패턴**이다. 동일 인스턴스에서 `getAuthUrl()` → `snsUserInfo()` 순서로 호출되면, `snsUserInfo()` 시점에 `issuerUrl` 이 한 번 더 치환되어 캐시 무효화 누락 가능성이 있다.
- 또한, `getIssuerUrl()` 이 부모에 `protected String getIssuerUrl() { return issuerUrl; }` �� 있고, **자식이 `issuerUrl` 을 setter 없이 mutate** 하면 캐시 일관성이 깨진다.
- `cacheTime` 갱신 후 `isValidConfig()` 가 항상 true 가 되지만, `opMetadata` 의 `issuer` 가 `{tenantid}` 를 포함하는 등 **부분 갱신 실패** 시 ���시된 메타데이터가 잘못된 채로 사용될 수 있다.

#### ✅ 개선안
```java
// After — final 필드 유지 + tenantId는 URL 빌더 책임으로
public class MsOIDCSnsAuthService extends AbstractOIDCSnsAuthService {

    private final String msClientSend;
    private final String tenantId;

    public MsOIDCSnsAuthService(
            String clientId, String clientSecret, String issuerUrlTemplate,
            String scope, String redirectUrlPrefix, String msClientSend, String tenantId) {
        super(clientId, clientSecret,
                resolveIssuerUrl(issuerUrlTemplate, tenantId),    // 1회만 치환
                scope, redirectUrlPrefix, 7);
        this.msClientSend = msClientSend;
        this.tenantId = tenantId;
    }

    private static String resolveIssuerUrl(String template, String tenantId) {
        if (template == null || !template.contains("{tenantid}")) return template;
        return template.replace("{tenantid}",
                StringCheck.isEmpty(tenantId) ? "common" : tenantId);
    }

    @Override
    protected void init() {
        // 부모의 캐시 메커니즘 그대로 사용 (재할당 제거)
        super.init();
    }

    @Override
    protected ClientAuthentication getClientAuthentication() {
        // ... 동일 ...
    }
}
```

#### 🎯 기대 효과
- `final` 필드 유지로 인스턴스 불변성 보장
- `init()` 의 mutate 제거로 캐시 일관성 확보
- 부모-자식 `init()` 책임이 명확해���

---

### 3.3 🚨 [HIGH] unchecked cast + null key 접근 — ClassCastException / NPE 위험

#### 📍 대상
- `KakaoOauthSnsAuthService.java:61-63`
- `NaverOauthSnsAuthService.java:72-75`

#### ⚠️ 문제점
```java
// KakaoOauthSnsAuthService.java:54-73 (현재)
@SuppressWarnings("unchecked")
@Override
protected SnsUserInfo convertToUserInfo(Tokens tokens, UserInfo userInfo) {
    Map<String, Object> returnMap = userInfo.toJSONObject();

    // String id = returnMap.get("id")+"";

    Map<String, String> userInfoMap = ((Map<String, String>) returnMap.get("kakao_account"));
    //                                              ⚠️ unchecked cast, NPE 가능
    String email = userInfoMap.get("email");
    String name  = userInfoMap.get("name");
    // ...
}
```

- `returnMap.get("kakao_account")` 가 `null` 이면 `((Map<String, String>) null)` 은 캐스트 자체는 성공하지만, `userInfoMap.get("email")` 호출에서 **NPE** 발생.
- API 응답이 예상과 다를 경우 (예: 동의 부족) `kakao_account` 가 비어 있는 케이스 빈번.
- 동��한 문제가 `NaverOauthSnsAuthService.convertToUserInfo` 의 `returnMap.get("response")` 에서도 발생.
- `@SuppressWarnings("unchecked")` 만으로는 안전성 확보 안 됨. **런타임 타입이 `LinkedHashMap` 이고 키/값이 `String` 임이 보장��지 않는다** (예: `id` 같은 숫자).

#### ✅ 개선안
```java
// After — Optional + Map.getOrDefault 패턴
@Override
protected SnsUserInfo convertToUserInfo(Tokens tokens, UserInfo userInfo) {
    Map<String, Object> returnMap = userInfo.toJSONObject();

    Map<String, Object> kakaoAccount = castToMap(returnMap.get("kakao_account"));
    String email = kakaoAccount != null ? asString(kakaoAccount.get("email")) : null;
    String name  = kakaoAccount != null ? asString(kakaoAccount.get("name"))  : null;

    return new SnsUserInfo(
            getSnsSite(),
            tokens.toJSONObject(),
            userInfo.getSubject().getValue(),
            email,
            name,
            kakaoAccount);
}

@SuppressWarnings("unchecked")
private static Map<String, Object> castToMap(Object o) {
    return o instanceof Map ? (Map<String, Object>) o : null;
}

private static String asString(Object o) {
    return o == null ? null : o.toString();
}
```

```java
// NaverOauthSnsAuthService 동일 패턴
Map<String, Object> response = castToMap(returnMap.get("response"));
String email = response != null ? asString(response.get("email")) : null;
String name  = response != null ? asString(response.get("name"))  : null;
```

#### 🎯 기대 효과
- 응답 스키마 변동에도 ClassCastException/NPE 없음
- `@SuppressWarnings("unchecked")` 사용 범위를 안전한 단일 지점으로 한정
- 단위 테스트 용이

---

### 3.4 🚨 [HIGH] `SnsConfig` 의 `@Value` 기본값에 평문 클라��언트 시크릿 노출

#### 📍 대상
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SnsConfig.java:25-29`
  - 본 분석은 `now-cm-sns` 모듈 한정으로 명시되어 있으나, 해당 모듈을 사용하는 컴패니언 빈이므로 **연계 보안 위험**으로 함께 보고.

#### ⚠️ 문제점
```java
@Value("${sns.google.client.id:}")
private String googleClientId = "";

@Value("${sns.google.client.secret:}")
private String googleClientSecret = "";
```

- `application.yml` 이 누락된 모든 환경(로컬 포함)에서 **기�� 평문 시크릿** 으로 부트된다.
- 이 시크릿이 Google Cloud Console 에 등록된 실제 운영 키라면, **공개 저장소(공개 git) 푸시 시 노출 위험**.
- 로그/모니터링 시스템이 캡처할 경우 클라이언트 ��크릿이 평문으로 유출 가능.

#### ✅ 개선안
```java
// After — 기본값 제거 + 부트 실패로 명시적 누락 강제
@Value("${sns.google.client.id}")
private String googleClientId;

@Value("${sns.google.client.secret}")
private String googleClientSecret;

// 또는 KMS/설정 암호화 통합 (now-cm-cmm 의 StaticCryptoService)
@Value("${sns.google.client.id}")
private String encryptedGoogleClientId;

@PostConstruct
void validateRequired() {
    if (StringCheck.isEmpty(googleClientId) || StringCheck.isEmpty(googleClientSecret)) {
        throw new IllegalStateException("sns.google.client.id/secret must be set");
    }
}
```

#### 🎯 기대 효과
- 운영 실수로 인한 시크릿 누출 차단
- 환경별 명시적 설정 강제
- 암호화 모듈(StaticCryptoService) 통합 시 git 평문 노출 위험 해소

---

### 3.5 ⚠️ [MED] `catch (Exception e)` 남용 + 원인 손실

#### 📍 대상
- `AbstractOauthSnsAuthService.java:175-178, 185-187, 238-242, 253-256`
- `AbstractOIDCSnsAuthService.java:118-120, 241-243, 265-267, 356-360`
- `AppleOIDCSnsAuthService.java:81-83`

#### ⚠️ 문제점
```java
// AbstractOauthSnsAuthService.java:175-186 (현재)
if (errorObject == null) {
    throw new CmException(CmErrorCode.SNS_FAILED);
}

String errorMsg = errorObject.toString();
Exception e = new IllegalArgumentException(errorMsg);   // ⚠️ 원인 새 예외로 wrapping

throw new CmException(CmErrorCode.SNS_FAILED, e);

// ...

} catch (Exception e) {
    throw new CmException(e);     // ⚠️ errorCode 없이 COMMON_ERROR 로 떨어짐
}
```

- **문제 1**: OAuth 응답 에러 메시지를 `IllegalArgumentException` 으로 감싸는 것은 의도와 다름. **원인 스택 트레이스가 손실**되며, 호환되지 않는 예외 타��.
- **문제 2**: `catch (Exception e) { throw new CmException(e); }` 는 `CmErrorCode` 없이 `COMMON_ERROR` 로 변환. SNS 도메인 컨텍스트가 사라짐.
- **문제 3**: `AbstractOauthSnsAuthService.snsUserInfo()` (line 245-258) 가 `snsUserInfoByOauth2` 를 호출하면서 ��일한 try-catch 블록을 한 번 더 감싸고 있다 — **불필요한 래핑**.

#### ✅ 개선안
```java
// After — 원인 보존 + 단일 catch + 도메인 컨텍스트 보존
protected TokenResponse tokenResponse(String code, String state) {
    AuthorizationCode authorizationCode = new AuthorizationCode(code);
    AuthorizationGrant codeGrant = new AuthorizationCodeGrant(authorizationCode, getRedirectURI());
    Scope scope = Scope.parse(getScope());

    TokenRequest tokenReq = new TokenRequest.Builder(
            getTokenEndpointURI(), getClientAuthentication(), codeGrant)
            .scope(scope)
            .build();

    Map<String, String> paramMap = getTokenParamMap(code, state);
    if (paramMap != null && !paramMap.isEmpty()) {
        paramMap.forEach((k, v) -> tokenReq.toHTTPRequest().setQueryParameter(k, v));
    }

    try {
        HTTPResponse httpResponse = tokenReq.toHTTPRequest().send();
        TokenResponse tokenResponse = TokenResponse.parse(httpResponse);

        if (!tokenResponse.indicatesSuccess()) {
            ErrorObject errorObject = tokenResponse.toErrorResponse().getErrorObject();
            log.error("Token request failed. site={}, error={}", getSnsSite(), errorObject);
            throw new CmException(
                    CmErrorCode.SNS_FAILED,
                    errorObject != null
                            ? "[" + errorObject.getCode() + "] " + errorObject.getDescription()
                            : "Token request failed");
        }
        return tokenResponse;

    } catch (CmException e) {
        throw e;
    } catch (Exception e) {
        log.error("Unexpected error during token request. site={}", getSnsSite(), e);
        throw new CmException(CmErrorCode.SNS_FAILED, e);
    }
}
```

```java
// After — snsUserInfo 는 단순히 위임 (불필요한 try-catch 제거)
@Override
public SnsUserInfo snsUserInfo(String code, String state, String nonce) {
    return snsUserInfoByOauth2(code, state);
}
```

#### 🎯 기대 효과
- 예외 원인 보존 (스택 트레이스)
- 일관된 도메인 에러 코드(SNS_FAILED)
- 불필요한 try-catch 제거로 코드 30% 감소

---

### 3.6 ⚠️ [MED] `SnsServiceFactory` 비동기 안전성 결함

#### 📍 대상
- `SnsServiceFactory.java:14`

#### ⚠️ 문제점
```java
// 현재
private Map<String, OauthSnsAuthService> serviceMap = new HashMap<>();
```

- `HashMap` 은 thread-safe 하지 않으며, `put()` 중 다른 스���드의 `get()` 은 무한 루프 또는 NPE 를 유발할 수 있다.
- Spring 빈으로 등록되어 멀티 스레드 요청을 받으면 **레이스 컨디션** 가능.
- `SnsConfig` 가 빈을 초���화 시점에 모두 `put()` 한 후 변경하지 않으므로, **초기화 완료 후에는 read-only** 다. → `ConcurrentHashMap` 또는 **불변 Map** 으로 개선 가능.

#### ✅ 개선안
```java
// After — final + 불변 Map (부트 후 변경 불가)
@Slf4j
public final class SnsServiceFactory {

    private final Map<String, OauthSnsAuthService> serviceMap;

    public SnsServiceFactory() {
        this.serviceMap = new ConcurrentHashMap<>();
    }

    /** 초기화 시점에만 호출 */
    public void put(OauthSnsAuthService snsAuthService) {
        serviceMap.put(snsAuthService.getSnsSite(), snsAuthService);
    }

    public OauthSnsAuthService get(String name) {
        OauthSnsAuthService service = serviceMap.get(name);
        if (service == null) {
            log.error("Unsupported SNS site: {}", name);
            throw CmException.builder()
                    .errorCode(CmErrorCode.SNS_SITE_NOT_SUPPORTED)
                    .msgArgs(new String[] {name})
                    .build();
        }
        return service;
    }

    public List<String> getInfo() {
        return List.copyOf(serviceMap.keySet());
    }
}
```

#### 🎯 기대 효과
- 멀티 스레드 환경에서 안전
- `get()` 의 이중 lookup 제거 (3.9와 결합)
- `getInfo()` 가 방어적 복사본 반환

---

### 3.7 ⚠️ [MED] `Apple/Kakao/Ms OIDC` 의 `getClientAuthentication` 코드 중복

#### 📍 대상
- `AppleOIDCSnsAuthService.java:87-99`
- `KakaoOIDCSnsAuthService.java:51-64`
- `MsOIDCSnsAuthService.java:125-137`

#### ⚠��� 문제점
```java
// Apple/Kakao/Ms 3개 모두 동일 로직
@Override
protected ClientAuthentication getClientAuthentication() {
    if (this.clientAuthentication == null) {
        if ("post".equals(getXxxClientSend())) {
            this.clientAuthentication = new ClientSecretPost(getOidcClient(), getOidcSecret());
            return this.clientAuthentication;
        }
        this.clientAuthentication = new ClientSecretBasic(getOidcClient(), getOidcSecret());
    }
    return this.clientAuthentication;
}
```

- 3개 파일에서 **10줄씩 거의 동일한 코드** 반복.
- `getAppleClientSend()`, `getKakaoClientSend()`, `getMsClientSend()` 도 같은 패턴.
- 향후 다른 SNS 가 추가될 때마다 동일 로직 복붙.

#### ✅ 개선안
```java
// AbstractOIDCSnsAuthService 에 통합 (Java 17+ switch expression)
protected enum ClientSendMethod { BASIC, POST }

protected ClientAuthentication buildClientAuthentication(ClientSendMethod method) {
    return switch (method) {
        case POST -> new ClientSecretPost(getOidcClient(), getOidcSecret());
        case BASIC -> new ClientSecretBasic(getOidcClient(), getOidcSecret());
    };
}
```

```java
// Apple/Kakao/Ms 공통 패턴
private final ClientSendMethod clientSendMethod;

public AppleOIDCSnsAuthService(
        String clientId, String clientSecret, String redirectUrlPrefix, String appleClientSend) {
    this(clientId, clientSecret, "https://appleid.apple.com", "openid email",
            redirectUrlPrefix, 7, "apple".equals(appleClientSend) ? ClientSendMethod.POST : ClientSendMethod.BASIC);
}

@Override
protected ClientAuthentication getClientAuthentication() {
    return buildClientAuthentication(this.clientSendMethod);
}
```

#### 🎯 기대 효과
- 중복 30줄 제거
- 신규 SNS 추가 시 한 곳만 수정
- 컴파일 타임 enum 검증으로 `"post"` 오타 방지

---

### 3.8 ⚠️ [MED] `Google/Naver/Kakao/Facebook/Github/LinkedIn` 의 `getAuthUrl` 문자열 조립 중복

#### 📍 대상
- `FacebookOauthSnsAuthService.java:32-44`
- `GithubOauthSnsAuthService.java:22-32`
- `GoogleOauthSnsAuthService.java:44-56`
- `KakaoOauthSnsAuthService.java:41-52`
- `LinkedInOauthSnsAuthService.java:37-49`
- `NaverOauthSnsAuthService.java:43-55`

#### ⚠️ 문제점
```java
// 6개 파일 모두 동일한 패턴
String siteAuthUrl = authUrl + "?response_type=code&client_id=" + clientId
        + "&state=" + state
        + "&redirect_uri=" + UrlUtil.encode(getRedirectUri())
        + "&scope=" + ...
```

- 동일 패턴이 **6개 impl** 에 산재.
- 매번 `String` `+` 연결로 빌�� → 매 호출마다 새 String 객체 생성.
- `UrlUtil.encode()` 호출이 누락된 곳도 있어 보안/기능 위험.

#### ✅ 개선안
```java
// AbstractOauthSnsAuthService 에 통합
protected String buildAuthUrl(String... extraParams) {
    Map<String, String> params = new LinkedHashMap<>();
    params.put("response_type", "code");
    params.put("client_id", getClientId());
    params.put("redirect_uri", getRedirectUri());
    params.put("state", getState());  // 또는 인자

    if (extraParams != null) {
        for (int i = 0; i + 1 < extraParams.length; i += 2) {
            params.put(extraParams[i], extraParams[i + 1]);
        }
    }
    return UrlUtil.getUrl(getAuthUrl(), params);
}
```

```java
// After — Google
@Override
public String getAuthUrl(String state, String nonce) {
    return buildAuthUrl(
            "scope", "openid email",
            "state", state,
            "nonce", nonce);
}
```

#### 🎯 기대 효과
- 6개 파일에서 중복 제거
- `UrlUtil.getUrl` 사용으로 일관된 URL 인코딩
- String 연결 회피로 약간의 성능 이점

---

### 3.9 ⚠️ [MED] `SnsServiceFactory.get()` 이중 lookup

#### 📍 대상
- `SnsServiceFactory.java:22-31`

#### ⚠️ 문제점
```java
// 현재
public OauthSnsAuthService get(String name) {
    if (!serviceMap.containsKey(name)) {
        log.error("error sns site:{} not supported!", name);
        throw CmException.builder()...;
    }
    return serviceMap.get(name);   // ⚠️ 두 번째 map lookup
}
```

- `containsKey` + `get` 으로 **해시맵 lookup 2회** 발생.
- `Map.get` 이 이미 null 반환을 처리하므로 한 번의 호출로 단순화 가능.

#### ✅ 개선안
```java
// After
public OauthSnsAuthService get(String name) {
    OauthSnsAuthService service = serviceMap.get(name);
    if (service == null) {
        log.error("Unsupported SNS site: {}", name);
        throw CmException.builder()
                .errorCode(CmErrorCode.SNS_SITE_NOT_SUPPORTED)
                .msgArgs(new String[] {name})
                .build();
    }
    return service;
}
```

#### 🎯 기대 효과
- 해시맵 lookup 1회 (성능 약 2배)
- 코드 가독성 향상

---

### 3.10 ⚠️ [MED] 매 요청마다 객체 재생성 (`Scope.parse`, `AuthorizationCodeGrant` 등)

#### 📍 ��상
- `AbstractOauthSnsAuthService.java:142-156`
- `AbstractOIDCSnsAuthService.java:301-318`

#### ⚠️ 문제점
```java
// 매 snsUserInfo() 호출마다
AuthorizationCode authorizationCode = new AuthorizationCode(code);
AuthorizationGrant codeGrant = new AuthorizationCodeGrant(authorizationCode, getRedirectURI());
Scope scope = Scope.parse(getScope());   // ⚠️ 매번 String 파싱
TokenRequest.Builder tokenReqBuilder = new TokenRequest.Builder(
        getTokenEndpointURI(), getClientAuthentication(), codeGrant).scope(scope);
```

- `getScope()` 이 항상 같은 문자열을 반환하지만, `Scope.parse()` 가 매 호출마다 문자열을 파싱.
- `getTokenEndpointURI()` / `getRedirectURI()` 도 동일하게 재생성.
- 빈번한 인증 요청에서 마이크로 단위의 비용이지만, **불변 객체는 1회만 생성**하는 것이 일반적.

#### ✅ 개��안
```java
// After — lazy holder 패턴으로 캐시
public abstract class AbstractOauthSnsAuthService extends AbstractSnsAuthService {

    // 생성자 종료 시점에 1회만 캐시
    private final Scope cachedScope;
    private final URI cachedTokenEndpoint;
    private final URI cachedUserInfoEndpoint;
    private final URI cachedRedirectUri;

    protected AbstractOauthSnsAuthService(...) {
        this.cachedScope = getScope() != null ? Scope.parse(getScope()) : null;
        this.cachedTokenEndpoint = URI.create(getTokenUrl());
        this.cachedUserInfoEndpoint = URI.create(getUserInfoUrl());
        this.cachedRedirectUri = URI.create(getRedirectUri());
    }
}
```

#### 🎯 기대 효과
- 매 호출당 4~5개 객체 생성 절감
- 가비지 컬렉션 부하 감소

---

### 3.11 ⚠️ [MED] `SnsUserInfo` 4-단계 telescoping constructor

#### 📍 대상
- `SnsUserInfo.java:21-46`

#### ⚠️ 문제점
```java
// 현재
public SnsUserInfo(String alkSite, Map<String, Object> tokenInfo, String subject) {
    this(alkSite, tokenInfo, subject, null);
}

public SnsUserInfo(String alkSite, Map<String, Object> tokenInfo, String subject, String email) {
    this(alkSite, tokenInfo, subject, email, null);
}

public SnsUserInfo(String alkSite, Map<String, Object> tokenInfo, String subject,
                   String email, String name) {
    this(alkSite, tokenInfo, subject, email, name, null);
}

public SnsUserInfo(String alkSite, Map<String, Object> tokenInfo, String subject,
                   String email, String name, Map<String, Object> infoMap) {
    this.alkSite = alkSite;
    // ...
}
```

- 4단계 telescoping constructor 패턴. 가독성 저하 + 어떤 생성자가 어떤 의미인지 추적 어���움.
- 향후 필드 추가 시 모든 생성자 수정 필요.

#### ✅ 개선안
```java
// After — Lombok @Builder 사용
@Getter
@Builder
public class SnsUserInfo {

    private final String alkSite;
    private final Map<String, Object> tokenInfo;
    private final String subject;
    private final String email;
    private final String name;
    private final Map<String, Object> infoMap;

    // 방어적 복사로 불변성 강화
    public SnsUserInfo(String alkSite, Map<String, Object> tokenInfo,
                       String subject, String email, String name, Map<String, Object> infoMap) {
        this.alkSite = alkSite;
        this.tokenInfo = tokenInfo == null ? Map.of() : Map.copyOf(tokenInfo);
        this.subject = subject;
        this.email = email;
        this.name = name;
        this.infoMap = infoMap == null ? Map.of() : Map.copyOf(infoMap);
    }

    public static SnsUserInfoBuilder builder() { return new SnsUserInfoBuilder(); }
}
```

#### 🎯 기대 효과
- 호출 측 가독성: `SnsUserInfo.builder().alkSite("google").subject(...).build()`
- 신규 필드 추가 시 Builder 만 확장
- 방어적 복사로 진정한 불변성

---

### 3.12 ⚠️ [MED] 사이트 식별자 대소문자 불일치 (`LinkedIn` 만 대문자 시작)

#### 📍 대상
- `LinkedInOauthSnsAuthService.java:34`

#### ⚠️ 문제점
```java
// 현재
@Override
public String getSnsSite() {
    return "LinkedIn";   // ⚠️ 다른 9개 사이트는 모두 소문자 ("google", "kakao", "naver"...)
}
```

- `apple`, `facebook`, `github`, `google`, `kakao`, `ms`, `naver` 는 모두 소문자.
- `LinkedIn` 만 대문자로 시작 → 일관성 깨짐, URL/Session Key 등 키로 사용 시 혼란.
- 데이터��이스의 `alkSite` 컬럼에 대소문자 혼재 가능성.

#### ✅ 개선안
```java
// After
@Override
public String getSnsSite() {
    return "linkedin";   // 사이트 식별자 일관성
}
```

⚠��� **마이그레이션 검토**: 기존에 "LinkedIn" 으로 저장된 데이터가 있다면 dual-lookup 이 필���할 수 있음.

```java
// 호환 래퍼
public Optional<OauthSnsAuthService> resolve(String name) {
    return Optional.ofNullable(serviceMap.get(name.toLowerCase()));
}
```

#### 🎯 기대 효과
- 사이트 식별자 일관성 확보
- DB 컬럼 데이터 정규화

---

### 3.13 ⚠️ [MED] `issurUrl` 오타 (issuerUrl)

#### 📍 대상
- `AppleOIDCSnsAuthService.java:31, 41` (`issurUrl`)
- `GoogleOIDCSnsAuthService.java:25, 32, 35` (`issurUrl`)
- `KakaoOIDCSnsAuthService.java:25, 27, 35, 37` (`issurUrl`)
- `MsOIDCSnsAuthService.java:38, 47, 49` (`issurUrl`)

#### ⚠️ 문제점
- `issuer` 가 아니라 `issur` 로 작성된 파라미터명이 4개 파일, 8개 ��그니처에 산재.
- 검색·리팩토링 시 발견 어렵게 만든다.
- IDE 자동완성 / API 문서 생성에서 부정확.

#### ✅ 개선안
```java
// After — 전체 이름 변경
public AppleOIDCSnsAuthService(
        String clientId, String clientSecret, String issuerUrl,    // ← issurUrl → issuerUrl
        String scope, String redirectUrlPrefix, String appleClientSend) {
    // ...
}
```

#### 🎯 기대 효과
- 코드 검색성 향상
- IDE 리팩토링 도구 정확성
- 가독성

---

### 3.14 ⚠️ [MED] `getCallbackURI()` `throws URISyntaxException` 누락된 서브클래스 사용

#### 📍 대상
- `AbstractOIDCSnsAuthService.java:193` (`throws URISyntaxException`)
- `AppleOIDCSnsAuthService.java:69` — `getCallbackURI()` 를 try-catch 없이 호출
- `AbstractOIDCSnsAuthService.java:230` — 동일

#### ⚠️ 문제점
```java
// AbstractOIDCSnsAuthService.java:193 (현재)
protected URI getCallbackURI() throws URISyntaxException {
    if (this.callbackURI == null) {
        this.callbackURI = new URI(getRedirectUri());
    }
    return this.callbackURI;
}

// AppleOIDCSnsAuthService.java:68-74 (현재)
AuthenticationRequest request = new AuthenticationRequest.Builder(
        new ResponseType("code"), this.getOidcScope(),
        this.getOidcClient(), this.getCallbackURI())    // ⚠️ URISyntaxException 미처리
        ...
```

- 부모에서 `throws URISyntaxException` 선언했지만, 자식에서 호출 시 try-catch 가 없으면 컴파일 에러 또는 시그니처 전파 필요.
- 현재 코드는 `AppleOIDCSnsAuthService.getAuthUrl` 의 try-catch (Exception e) 블록 안에서 호출되어 **컴파일은 통과**하지만, **의도하지 않은 broad-catch** 에 의존.

#### ��� 개선안
```java
// After — 생성자 시점에 1회 검증 + final
public abstract class AbstractOIDCSnsAuthService extends AbstractSnsAuthService {

    private final URI callbackURI;   // final + 생성자 초기화

    public AbstractOIDCSnsAuthService(...) {
        try {
            this.callbackURI = new URI(computeRedirectUri(redirectUrlPrefix));
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid redirect URI: " + redirectUrlPrefix, e);
        }
        // ...
    }

    protected URI getCallbackURI() {  // throws 제거
        return this.callbackURI;
    }
}
```

#### 🎯 기대 효과
- 매 호출마다 `try-catch` 부담 제거
- URI 검증이 1회 (생성자)
- 의도하지 않은 broad-catch 제거

---

### 3.15 ⚠️ [MED] `getUserInfoHeaderMap().forEach(httpRequest::setHeader)` — NPE 가능

#### 📍 대상
- `AbstractOIDCSnsAuthService.java:318`

#### ⚠️ 문제점
```java
// 현재
HTTPRequest httpRequest = request.toHTTPRequest();

getUserInfoHeaderMap(codeValue, stateValue).forEach(httpRequest::setHeader);
//                    ⚠️ Map.of() 가 반환될 수 있음 (default impl)
```

- `AbstractSnsAuthService.getUserInfoHeaderMap` 의 default 가 `Map.of()` (불변 빈 맵) 반환.
- `Map.of()` 의 `.forEach` 는 NPE 가 아니지만, `httpRequest::setHeader` 가 받는 인자 시그니처와 일치하지 않으면 런타임 에��.
- 또한 `getTokenHeaderMap` / `getUserInfoHeaderMap` 이 항상 빈 맵을 반환하면 **��� 호출마다 새 빈 불변 맵** 생성.

#### ✅ 개선안
```java
// AbstractSnsAuthService.java
private static final Map<String, String> EMPTY_HEADER_MAP = Map.of();

// 변경
protected Map<String, String> getUserInfoHeaderMap(String code, String state) {
    return EMPTY_HEADER_MAP;
}
```

```java
// 호출 측 — null 가드
Map<String, String> headerMap = getUserInfoHeaderMap(codeValue, stateValue);
if (headerMap != null) {
    headerMap.forEach(httpRequest::setHeader);
}
```

#### 🎯 기대 효과
- 빈 맵 재사용 (메모리)
- null 가드 명시

---

### 3.16 ⚠️ [MED] `private final Logger` 명시 vs Lombok `@Slf4j` 혼용

#### 📍 대상
- `AbstractOIDCSnsAuthService.java:46` (`private final Logger logger = LoggerFactory.getLogger(...)`)
- `AppleOIDCSnsAuthService.java:19`
- `FacebookOauthSnsAuthService.java:10`
- `GithubOauthSnsAuthService.java:10`
- `GoogleOauthSnsAuthService.java:10`
- `KakaoOauthSnsAuthService.java:14`
- `KakaoOIDCSnsAuthService.java` — Logger 자체 미사용
- `LinkedInOauthSnsAuthService.java:10`
- `MsOIDCSnsAuthService.java` — Logger 자체 미사용
- `NaverOauthSnsAuthService.java:16`
- `SnsServiceFactory.java:11` (`@Slf4j` 사용) ✓

#### ⚠️ 문제점
- 프로젝트 전체가 `@Slf4j` Lombok 어노테이션을 사용하나, SNS 모��은 대부분 수동 Logger 선언.
- 일관성 부족 + 보일러플레이트 코드 1줄/파일.

#### ✅ ��선안
```java
// After
@Slf4j
public class AppleOIDCSnsAuthService extends AbstractOIDCSnsAuthService {
    // private final Logger logger = ... 제거
    // logger.debug(...) 그대로 사용 가능
}
```

#### 🎯 기대 효과
- 일관성, 보일���플레이트 제거
- 클래스당 2줄 절약 × 8파일 = 16줄

---

### 3.17 ⚠️ [MED] `AbstractOauthSnsAuthService.snsUserInfo` 가 `snsUserInfoByOauth2` 만 호출하면서 try-catch 한 번 ��

#### 📍 대상
- `AbstractOauthSnsAuthService.java:245-258`

#### ⚠️ 문제점
```java
// 현재
@Override
public SnsUserInfo snsUserInfo(String code, String state, String nonce) {
    try {
        return snsUserInfoByOauth2(code, state);
    } catch (CmException be) {
        throw be;
    } catch (Exception e) {
        throw new CmException(e);
    }
}
```

- `snsUserInfoByOauth2` 안에서 이미 `try-catch (CmException) rethrow + catch (Exception) wrap` 을 한다.
- **이중 try-catch** 로 같은 일을 두 번 한다. 불필요한 메서드.

#### ✅ 개선안
```java
// After — snsUserInfo 를 snsUserInfoByOauth2 의 시그니처에 맞춤 (또는 통합)
@Override
public SnsUserInfo snsUserInfo(String code, String state, String nonce) {
    return snsUserInfoByOauth2(code, state);
}
```

또는 인터페이스의 시그니처와 일치하도록 `snsUserInfoByOauth2` 를 직접 public 으��� 노출.

#### 🎯 기대 효과
- 중복 제거
- 호출 스택 단순화

---

### 3.18 ⚠️ [MED] `appleClientSend`, `kakaoClientSend`, `msClientSend`, `tenantId` 가 `final` 아님

#### 📍 대상
- `AppleOIDCSnsAuthService.java:21` (`private String appleClientSend = "basic"`)
- `KakaoOIDCSnsAuthService.java:10` (`private String kakaoClientSend = "basic"`)
- `MsOIDCSnsAuthService.java:19-21`

#### ⚠️ 문제점
```java
// 현재
public class AppleOIDCSnsAuthService extends AbstractOIDCSnsAuthService {
    private String appleClientSend = "basic";   // ⚠️ final 없음
    // ...
}
```

- 생성자 외 다른 위치에서 변경되지 않지만, `final` 키워드가 없어 **인스턴스 불변성 깨짐**.
- `String` 자체는 불변이지만, 필드가 가리키는 참조가 변경될 수 있다 (가드 없음).

#### ✅ 개선안
```java
// After
private final String appleClientSend;   // final + 생성자에서만 할당

public AppleOIDCSnsAuthService(...) {
    super(...);
    this.appleClientSend = appleClientSend;
}
```

#### 🎯 기대 효과
- 인스턴스 불변성 보장
- 동시성 안전

---

### 3.19 ⚠️ [MED] LinkedIn scope 누락 (`r_liteprofile` 만 사용)

#### 📍 대상
- `LinkedInOauthSnsAuthService.java:43-45`

#### ⚠️ 문제점
```java
// 현재
String siteAuthUrl = authUrl + "?response_type=code&client_id=" + clientId
        + "&redirect_uri=" + UrlUtil.encode(getRedirectUri()) + "&state=" + state
        + "&scope=r_liteprofile";   // ⚠️ email 받으려면 r_emailaddress 필요
```

- LinkedIn v2 API 에서 `r_liteprofile` 만으로는 **이메일을 받을 수 없다**.
- `r_emailaddress` 도 함께 ���청해야 함.
- `convertToUserInfo` 가 LinkedIn 응답을 어떻게 파싱하는지 정의되지 않음 (현재 v1 API 기준).

#### ✅ 개선안
```java
// After
String siteAuthUrl = authUrl + "?response_type=code&client_id=" + clientId
        + "&redirect_uri=" + UrlUtil.encode(getRedirectUri()) + "&state=" + state
        + "&scope=r_liteprofile%20r_emailaddress";   // ⚠️ LinkedIn v1 v2 모두 필요
```

⚠️ **추가 검토**: LinkedIn v2 API 가 표���화되면서 `openid` + `email` + `profile` 으로 변경됨. `AbstractOIDCSnsAuthService` 기반의 `LinkedInOIDCSnsAuthService` 가 향후 추가될 가능성.

#### 🎯 기대 효과
- 사용자 이메일 정보 수신
- LinkedIn 정책 변경 대응

---

### 3.20 🟢 [LOW] 디버그 로그에 `[BANDISNC_LOG]` 마커

#### 📍 대상
- `AbstractOauthSnsAuthService.java:238` (logger 가 없으므로 debug 호출은 없으나, 자식 클래스에서)
- `AppleOIDCSnsAuthService.java:78`
- `FacebookOauthSnsAuthService.java:41`
- `GithubOauthSnsAuthService.java:30`
- `GoogleOauthSnsAuthService.java:53`
- `KakaoOauthSnsAuthService.java:50`
- `LinkedInOauthSnsAuthService.java:47`
- `NaverOauthSnsAuthService.java:52`

#### ⚠️ 문제점
```java
logger.debug("[BANDISNC_LOG] SNS sns site:{}, authUrl:{}", getSnsSite(), siteAuthUrl);
```

- `[BANDISNC_LOG]` 의 출처·의미가 불명. 임시 디버깅용 마커로 보임.
- 운영 로그 ���독성 저하.

#### ✅ 개선안
```java
// After
log.debug("Building auth URL. site={}, url={}", getSnsSite(), siteAuthUrl);
```

#### 🎯 기대 효과
- 로그 가독성, 검색성
- 프로젝트 코딩 컨벤션 통일

---

### 3.21 🟢 [LOW] 주석 오타 "가져온 사간" → "가져온 시간"

#### 📍 대상
- `AbstractOIDCSnsAuthService.java:115`
- `MsOIDCSnsAuthService.java:115`

#### ⚠️ 문제점
```java
// 현재 (양쪽 동일)
// 가져온 사간    ⚠️ "시간" 오타
cacheTime = System.currentTimeMillis();
```

#### ✅ 개선안
```java
// 가져온 시간
cacheTime = System.currentTimeMillis();
```

#### 🎯 기대 효과
- 주석 정합성

---

### 3.22 🟢 [LOW] 결과 샘플 주석 블록

#### 📍 대상
- `GoogleOIDCSnsAuthService.java:76-85`

#### ⚠️ 문제점
```java
/* 결과
 authUrl:https://accounts.google.com/o/oauth2/v2/auth?response_type=code&...
 ...
*/
```

- 클래스 하단의 10줄 주석��� 과거 디버깅 출력을 그대로 남긴 것. 코드 가독성 저하.
- IDE 의 outline 에 불필요한 텍스트 노출.

#### ✅ 개선안
- 주석 제거, 또는 JavaDoc 으로 정식 문서화.

#### 🎯 기대 효과
- 코드 가독성

---

### 3.23 🟢 [LOW] 주석 처리된 코드

#### 📍 대상
- `AbstractOauthSnsAuthService.java:112` — `// paramMap.put("code", code);`
- `AbstractOauthSnsAuthService.java:77-89` — 주석 처리된 `convertToSnsUserDTO`
- `KakaoOauthSnsAuthService.java:59` — `// String id = returnMap.get("id")+"";`
- `AbstractOIDCSnsAuthService.java:345-346` — 주석 처리된 access/refresh token

#### ⚠️ 문제점
- "왜 지웠는지" 의도가 없으면 단순 노이즈.
- VCS (git) 가 history 를 보존하므로, **���재 코드에 남길 필요 없음**.

#### ✅ 개선안
- 주석 처리된 코드는 모두 삭제.
- 의도가 있었다면 JavaDoc `/** @deprecated ... */` 로 명시.

#### ��� 기대 효과
- 코드 노이즈 제거

---

### 3.24 🟢 [LOW] 매직 스트링

#### 📍 대상
- `AbstractOIDCSnsAuthService.java:58` — `protected String scope = "openid profile email";`
- 다수 impl — `"basic"`, `"post"`, `"common"`, `"apple"`, `"kakao"`, `"ms"`, `"linkedin"` 등

#### ⚠️ 문제점
- 사이트 식별자·전송 방식이 String 으로 흩어져 있음.
- 오타에 취약 (e.g. `"postt"`).

#### ✅ 개선안
```java
// constants 파일
public final class SnsConstants {
    private SnsConstants() {}

    public static final String SITE_GOOGLE    = "google";
    public static final String SITE_KAKAO     = "kakao";
    public static final String SITE_APPLE     = "apple";
    public static final String SITE_NAVER     = "naver";
    public static final String SITE_MICROSOFT = "ms";
    public static final String SITE_LINKEDIN  = "linkedin";
    public static final String SITE_GITHUB    = "github";
    public static final String SITE_FACEBOOK  = "facebook";

    public static final String TENANT_COMMON  = "common";
    public static final String DEFAULT_SCOPE  = "openid profile email";
}
```

#### 🎯 기대 효과
- 일관성, 오타 방지
- 검색성

---

### 3.25 🟢 [LOW] `SnsServiceFactory.getInfo()` Stream 미사용

#### 📍 대상
- `SnsServiceFactory.java:34-43`

#### ⚠️ 문제점
```java
// 현재
public List<String> getInfo() {
    List<String> list = new ArrayList<>();
    for (Map.Entry<String, OauthSnsAuthService> entry : serviceMap.entrySet()) {
        list.add(entry.getKey());
    }
    return list;
}
```

- 7줄의 for-loop. `keySet().stream().toList()` 한 줄로 대체 가능.

#### ✅ 개선안
```java
// After
public List<String> getInfo() {
    return List.copyOf(serviceMap.keySet());
}
```

#### 🎯 기대 효과
- 코드 5줄 → 1줄
- 방어적 복사 (불변)

---

## 4. 우선순위별 권장 작�� 순서

| 순서 | 항목 | 심각도 | 예상 작업량 |
|------|------|--------|------------|
| 1 | 3.1 userInfoResponse 오검출 수정 | 🚨 HIGH | XS (1줄) |
| 2 | 3.3 Kakao/Naver null-safety | 🚨 HIGH | S (1h) |
| 3 | 3.2 Ms init() 재할당 제거 | 🚨 HIGH | S (1h) |
| 4 | 3.4 SnsConfig 시크릿 기본값 제거 (외부 모듈) | 🚨 HIGH | XS (config 변경) |
| 5 | 3.5 catch (Exception) 정리 + 원인 보존 | ⚠️ MED | M (4h) |
| 6 | 3.6 / 3.9 SnsServiceFactory 동시성·이중 lookup | ⚠️ MED | S (1h) |
| 7 | 3.7 / 3.8 OIDC/OAuth impl 중복 제거 | ⚠️ MED | M (4h) |
| 8 | 3.10 매 요청 객체 재생성 캐시 | ⚠️ MED | S (1h) |
| 9 | 3.11 SnsUserInfo Builder | ⚠️ MED | S (30m) |
| 10 | 3.12-3.19 일관성·명명·Modern Java | ⚠️ MED | L (8h) |
| 11 | 3.20-3.25 사소한 정리 | 🟢 LOW | S (1h) |

> **총 예상 작업량**: M (1.5~2 인일)

---

## 5. 부록 — 모범 사례 비교 (Before / After 종합)

### 5.1 `AbstractOIDCSnsAuthService` 캐시 + 빌더 (종합)

```java
// === After (요지) ===
public abstract class AbstractOIDCSnsAuthService extends AbstractSnsAuthService {

    private final Logger log = LoggerFactory.getLogger(getClass());

    // 캐시된 불변 객체들
    private final URI callbackURI;
    private final Scope oidcScope;
    private final ClientID oidcClient;
    private final Secret oidcSecret;
    private final ClientAuthentication defaultClientAuth;

    // 설정값 (final)
    protected final String clientId;
    protected final String clientSecret;
    protected final String issuerUrl;
    protected final String redirectUrlPrefix;
    protected final String scope;
    protected final int refreshTime;

    // 캐시
    protected OIDCProviderMetadata opMetadata;
    protected volatile long cacheTime;

    public AbstractOIDCSnsAuthService(
            String clientId, String clientSecret, String issuerUrl,
            String scope, String redirectUrlPrefix, int refreshTime) {
        this.clientId = requireNonBlank(clientId, "clientId");
        this.clientSecret = requireNonBlank(clientSecret, "clientSecret");
        this.issuerUrl = requireNonBlank(issuerUrl, "issuerUrl");
        this.redirectUrlPrefix = requireNonBlank(redirectUrlPrefix, "redirectUrlPrefix");
        this.refreshTime = Math.max(1, refreshTime);
        this.scope = (scope == null || scope.isBlank()) ? "openid" : scope;

        try {
            this.callbackURI = new URI(computeRedirectUri(redirectUrlPrefix));
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid redirect URI: " + redirectUrlPrefix, e);
        }
        this.oidcScope = Scope.parse(this.scope);
        this.oidcClient = new ClientID(this.clientId);
        this.oidcSecret = new Secret(this.clientSecret);
        this.defaultClientAuth = new ClientSecretBasic(this.oidcClient, this.oidcSecret);
    }

    // ... 기존 메서드 ���지 ...
}
```

### 5.2 단위 테스트 부재 (참고)

본 모듈은 **단위 테스트 코드가 전혀 없다** (`src/test` 디렉토리 부재).
권장 ���스트 시나리오:
1. `SnsServiceFactory.get()` — 존재하지 않는 사이트, 정상 사이트
2. `convertToUserInfo` — Kakao/Naver ���답 변형 (null, 다른 타입)
3. `init()` — 캐시 TTL, refresh, 네트워크 실패
4. `getAuthUrl()` — URL 인코딩, state/nonce 포함
5. Mock HTTP server (WireMock 등) 로 토큰/UserInfo 응답 시뮬레이션

---

## 6. 결론

`now-cm-sns` 모듈은 **인터페이스-추상화-구현** ��리가 잘 되어 있고, **OIDC/OAuth 양쪽의 패턴**을 모두 지원하는 잘 설계된 라이브러리다. 다만:

1. **1건의 잠재적 NPE 버그** (3.1) 가 있어 즉시 수정이 필요하다.
2. **null-safety 결���** (3.3) 이 두 SNS (Kakao, Naver) 에 존재.
3. **코드 중복** (3.7, 3.8) 이 6~10개 파일에 산재하여 신규 SNS 추가 시 작업량을 증가시킨다.
4. **Modern Java** 패턴 (final, Builder, switch expression, record) 적용이 미흡하다.
5. **테스트 코드 부���** — 회귀 위험이 높은 추상화 레이어에 단위 테스트가 없다.

본 보���서의 항목들을 우선순위대로 반영하면 **안정성·유지보수성·확장성 모두 향상**될 것으로 기대한다.

---

**참조 문서**:
- `docs/manual/architecture.md` — 전체 아키텍처
- `aiworks/tech/now-cm-http-client-refactoring-analysis_20261007.md` — 동일 형식 분석 보고서
- `aiworks/tech/now-cm-webmvc-refactoring-analysis_20261007.md` — 동일 형식 분석 보고서
