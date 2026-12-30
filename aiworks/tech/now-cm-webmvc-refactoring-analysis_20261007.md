# now-cm-webmvc 리팩토링 분석 보고서

| 항목 | 값 |
|------|-----|
| 작성일 | 2026-10-07 |
| 작성자 | AI Agent (분석만 수행, 소스 미수정) |
| 분석 대상 | `now-cm/now-cm-webmvc`, `now-cm/now-cm-webmvc-boot`, `now-cm/now-cm-webmvc-upload` (총 67 Java 파일) |
| 작업 성격 | **분석·제안 단계 (실제 코드 수정 없음)** |

---

## 0. 개요

### 0.1 분석 배경
- 작업지시자 요청에 따라 `now-cm-webmvc` 계열 모듈(Spring MVC 부트, 필터, 액션 추상화, 파일 업로드/다운로드)을 정적 분석.
- 본 보고서는 **개선 제안 정리**이며, 실제 소스 수정은 포함하지 않는다.
- AGENTS.md 규칙에 따라 실제 리팩토링을 진행하려면 GitHub Issue 등록 → 작업지시자 승인 → 수행 계획서 → 구현 계획서 순서가 필요하다.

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
- Spring Boot: **4.1.1**, Spring Framework: **7.0.8**
- Servlet API: **Jakarta Servlet 6.1.0**

---

## 1. 분석 대상 구조

```
now-cm/
├── now-cm-webmvc/                         (44 Java files)
│   ├── controller/abst/                   — AbstractCmErrorController, Abstract*ActionController
│   ├── ctx/                               — AuditFlusher, CmRequestContextTaskDecorator
│   ├── filter/                            — AbstractWebmvcFilter + 3 impl (access/crypto/context)
│   ├── http/                              — Servlet wrapper, action/service 추상화, WebMvc Request/Response/Exchange
│   ├── service/impl/                      — CmCookieService(773줄), CmMessageService, CmWebMsgCryptoService
│   └── util/                              — HttpUtil
├── now-cm-webmvc-boot/                    (10 Java files)
│   ├── config/                            — AbstractCmActionConfig, AbstractCommonBeanConfig, Abstract*Properties
│   ├── exception/                         — AbstractExceptionHandler, AbstractGlobalExceptionHandler, AbstractGlobalRestExceptionHandler, AbstractCmErrorAttributes
└── now-cm-webmvc-upload/                  (13 Java files)
    ├── controller/                        — DefaultFileUploadController, DefaultFileDownController
    ├── controller/abst/                   — AbstractFileUploadController, AbstractFileDownController, AbstractFileStreamController
    └── FileUploadInfo.java                (429 lines)
```

### 1.1 주요 대형 파일

| 파일 | 라인 | 책임 |
|---|---:|---|
| `CmCookieService.java` | 773 | 쿠키 생성·조회·삭제 (오버로드 다수) |
| `AbstractTemplateHttpService.java` | 523 | 템플릿 기반 HTTP 서비스 추상화 |
| `FileUploadInfo.java` | 429 | 업로드 메타데이터 + 썸네일 생성 |
| `AbstractTemplateHtmlHttpAction.java` | 426 | 템플릿 기반 HTML 액션 추상화 |
| `CmHttpServletRequestWrapper.java` | 369 | 요청 재작성 가능 래퍼 |
| `AbstractHttpParamService.java` | 366 | 세션/캐시 기반 파라미터 서비스 |
| `CmHttpServletResponseWrapper.java` | 341 | 응답 버퍼링 래퍼 |

---

## 2. 발견 항목 (요약)

| # | 심각도 | 분류 | 항목 | 대상 위치 |
|---|--------|------|------|-----------|
| 1 | 🚨 HIGH | 보안/기능 | 접근 권한 필터의 허용/거부 조건 **반전** (fail-open) | `CmAccessUrlHttpFilter#doFilterInternal:49-57` |
| 2 | 🚨 HIGH | 기능 | 자식이 부��� 필드를 가려 NPE 발생 | `AbstractTemplateRestHttpAction:24-45` |
| 3 | 🚨 HIGH | 보안 | 쿠키 보안 기본값·SameSite·만료가 실제 생성에 미반영 | `CmCookieService` 전반 |
| 4 | 🚨 HIGH | 감사/보안 | 클라이언트 지정 프록시 헤더를 실제 IP로 신뢰 | `HttpUtil#getRemoteIp:158-196` |
| 5 | 🚨 HIGH | 보안 | 삭제·썸네일 경로에 디렉터리 이탈 검증 없음 | `AbstractFileUploadController/AbstractFileDownController` |
| 6 | 🚨 HIGH | 성능/안정성 | 암호화 응답 버퍼가 무제한 (OOM 위험) | `CmHttpServletResponseWrapper:19-20` |
| 7 | 🚨 HIGH | 성능/안정성 | 1억 픽셀 이미지의 전체 디코딩 허용 (≈400MB) | `FileUploadInfo#createThumbnail:309-371` |
| 8 | 🚨 HIGH | 기능/안정성 | 비동기 응답 암호화를 `onComplete()`에서 수행 | `CmCryptoHttpFilter#doGraphQLEncrypt:110-193` |
| 9 | 🚨 HIGH | 견고성 | 암호화 요청 JSON의 구조·타입·필수값 검증 부재 | `AbstractHttpDataCryptoService#decryptGraphQL:80-106` |
| 10 | 🚨 HIGH | 견고성 | REST 예외 핸들러가 모든 예외를 500으로 변환 | `AbstractGlobalRestExceptionHandler#processException:35-41` |
| 11 | 🚨 HIGH | 보안 | 내부 예외 메시지를 응답에 그대로 노출 | `AbstractExceptionHandler#i18n:29-30` 등 |
| 12 | ⚠️ MED | 견고성 | 원본 저장 후 분석·DB 저장 실패 시 고아 파일 | `FileUploadInfo#from:239-261` |
| 13 | ⚠️ MED | 설계 | 세 엔드포인트가 같은 URL 설정 키 공유 | `DefaultFileUploadController:32,43-46,66-69` |
| 14 | ⚠️ MED | 설계 | 원격 저장소 다운로드도 로컬 파일 존재 검사를 먼저 수행 | `AbstractFileDownController#getInputStream:142-150` |
| 15 | ⚠️ MED | 보안 | DTO 바인딩 오류 무시 + mass assignment 위험 (3곳 중복) | `bindToDTO` 3곳 |
| 16 | ⚠️ MED | 성능 | 조회·삭제만 해도 세션 생성 (`getSession()`) | `AbstractHttpParamService` 전반 |
| 17 | ⚠️ MED | 정확성 | GET 파라미터 직접 파싱이 인코딩된 이름 처리 실패 | `AbstractHttpParamService#saveGetParam:324-365` |
| 18 | ⚠️ MED | 성능 | 요청 Wrapper InputStream이 배열 읽기를 바이트별로 처리 | `CmHttpServletRequestWrapper#getInputStream:314-344` |
| 19 | ⚠️ MED | 불변성 | 파라미터 Map 불변성이 배열까지 보호 못함 | `CmHttpServletRequestWrapper` 전반 |
| 20 | ⚠️ MED | 정확성 | 동일 이름 쿠키 중복으로 필수 쿠키 존재 검사 오류 | `CmCookieService#isExist(List,Cookie[]):683-706` |
| 21 | ⚠️ MED | 중복 | 두 템플릿 기반 클래스에 화면 정책 중복 | `AbstractTemplate*` 2개 |
| 22 | ⚠️ MED | 동시성/문맥 | ScopedValue 처리의 이중 래핑 + MDC 전체 삭제 | `CmRequestContextTaskDecorator#decorate:15-39` |
| 23 | ⚠️ MED | 견고성 | ErrorAttributes가 모든 오류 상태를 BAD_REQUEST로 덮어씀 | `AbstractCmErrorAttributes:20-27,42-57` |
| 24 | ⚠️ MED | 설정 | `@Value` 6개보다 검증 가능한 `ConfigurationProperties`가 적합 | `AbstractCommonBeanConfig:21-38` |
| 25 | ⚠️ MED | 불변성 | `ConfigurationProperties` Map을 직접 노출·보관 | `HttpActionUrlNameProperties:8-20` |
| 26 | ⚠️ MED | 정확성 | `int` 곱셈 오버플로 + 시간 비교 부정확 | `AbstractWebmvcFilter#isValidData:93-105` |
| 27 | 🟢 LOW | 기능 | `getParam()`이 실제 요청 값을 버림 (빈 if 본문) | `CmWebMvcRequest#getParam:63-69` |
| 28 | 🟢 LOW | 성능/정확성 | AJAX 판별 정규식 + Content-Disposition 수동 파싱 | `HttpUtil#isAjax, #getUploadCount` |
| 29 | 🟢 LOW | 기능 | `getLogoutUrl()`이 `loginUrl`을 반환 | `AbstractHttpModelService#getLogoutUrl:109-112` |
| 30 | 🟢 LOW | 동시성 | `getExtJsVersion` 지연 초기화 + 동시성 안전성 부족 | `AbstractHttpModelService#getExtJsVersion:176-190` |
| 31 | 🟢 LOW | Modern API | `instanceof` 패턴 / `Map.forEach` / Sequenced Collections 적용 가능 | 다수 |
| 32 | 🟢 LOW | Modern API | Record 전환 후보 (`HttpActionUrlNameProperties`, `CmWebMvcExchange`) | 2개소 |
| 33 | 🟢 LOW | 자원 | Reader 소비 지점의 종료 책임 불명확 | `AbstractHttpDataCryptoService#decryptGraphQL:75-76` |
| 34 | 🟢 LOW | 미구현 | `AuditFlusher`는 stub 상태 (tenant ID만 변수에 담음) | `AuditFlusher#flush:10-23` |

---

## 3. 모듈별 핵심 리스크

| 모듈 | 핵심 리스크 |
|---|---|
| **now-cm-webmvc** | 접근 권한 조건 반전·쿠키 정책 미반영이 최우선. 비동기 암호화 완료 시점·무제한 응답 버퍼·프록시 IP 신뢰가 위험. 템플릿 중복·세션 공유 Map은 유지보수·동시성 부담. |
| **now-cm-webmvc-boot** | 모든 예외를 500으로 변환·내부 예외 메시지 노출·상태 덮어쓰기. @Value 6개 분산 설정의 검증 부재. |
| **now-cm-webmvc-upload** | 삭제·썸네일 경로 검증 불일치·이미지 디코딩 메모리 상한(100M 픽셀 ≈ 400MB)이 핵심. 저장 실패 시 고아 파일·URL 설정 키 충돌. 원격 저장소 다운로드가 로컬 존재 검사에 막힘. |

---

## 4. 즉시 적용 가능한 Quick Win 3가지

1. **권한 필터 조건 수정** — `checkAccess()`가 `false`일 때 거부하도록 변경하고, 미로그인/권한 없음/허용 3가지 회귀 테스트 추가.
2. **필드 가림 제거** — `AbstractTemplateRestHttpAction`의 `httpModelService` 필드 선언을 삭제하고 부모 final 필드 사용.
3. **응답 버퍼 크기 제한** — `ByteArrayOutputStream`에 `MAX_RESPONSE_BYTES` 상한을 적용해 OOM 방지.

---

# 5. HIGH 항목 상세

## 🚨 [High-1] 접근 권한 필터의 허용/거부 조건이 반전됨 (fail-open)

**대상**: `com.nowone.web.mvc.cm.filter.impl.CmAccessUrlHttpFilter#doFilterInternal` (49–57줄), `#checkAccess` (36–46줄)

**현재 코드의 문제점**
- `checkAccess()`가 `true`(허용)일 때 403을 던지고, `false`(거부)일 때 통과시킴 → **fail-open 보안 결함**
- 필터에서 던진 `ResponseStatusException`이 MVC 예외 처리기에 의해 항상 처리된다고 보장할 수 없음
- 다른 보안 계층이 존재해도 이 필터 자체의 조건 반전은 확정적 오류

**개선 코드 (Before / After)**

```java
// Before
if (checkAccess(request)) {
    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
}
filterChain.doFilter(request, response);

// After
if (!checkAccess(request)) {
    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied");
    return;
}
filterChain.doFilter(request, response);
```

**기대 효과**: 권한 검사 정상화, fail-closed 동작, 명확한 403 응답. 미로그인/권한 없음/허용 회귀 테스트 최우선.

---

## 🚨 [High-2] 자식이 부모 필드를 가려 NPE 발생

**대상**: `AbstractTemplateRestHttpAction` (24–45줄), `#getLoginInfo` (48–49줄), `#processForbiddenApi` (143–155줄) / 부모: `AbstractHttpAction` (13, 19–23줄)

**현재 코드의 문제점**
- 부모가 생성자 주입으로 `httpModelService`를 초기화하지만, 자식이 **동일 이름의 필드를 다시 선언**하고 초기화하지 않음
- 자식의 `getProperty()`, `getLoginInfo()`, `processForbiddenApi()`는 부모가 아닌 **null인 자식 필드**를 참조 → NPE 확정

**개선 코드 (Before / After)**

```java
// Before — AbstractTemplateRestHttpAction
protected HttpModelService httpModelService;  // 부모 필드 가림

public AbstractTemplateRestHttpAction(HttpModelService httpModelService, ...) {
    super(httpModelService, cmMessageService, errorMsgService);
    // this.httpModelService 대입 누락
}

// After — 자식의 중복 필드 선언을 제거하고 부모 final 필드 사용
public AbstractTemplateRestHttpAction(
        HttpModelService httpModelService,
        CmMessageService cmMessageService,
        ErrorMsgService errorMsgService,
        String basePath,
        String prefixTpl) {
    super(
        Objects.requireNonNull(httpModelService, "httpModelService"),
        Objects.requireNonNull(cmMessageService, "cmMessageService"),
        Objects.requireNonNull(errorMsgService, "errorMsgService"));
    this.basePath = Objects.requireNonNull(basePath, "basePath");
    this.prefixTpl = Objects.requireNonNull(prefixTpl, "prefixTpl");
}
```

**기대 효과**: NPE 제거, 의존성 불변성 보장, 잘못된 인수 조기 발견

---

## 🚨 [High-3] 쿠키 보안 정책이 실제 쿠키에 반영되지 않음

**대상**: `CmCookieService` — 생성자 (43–45줄), `#newCookie` (187–212, 251–274줄), `#addCookies` (411–435줄)

**현재 코드의 문제점**
- 기본 `HttpOnly=true`, `Secure=true`를 선언했지만 기본 오버로드는 `false` 전달
- `defaultSameSite` 설정이 **생성되는 쿠키에 설정되지 않음**
- 4인자 생성자는 전달받은 `defaultSameSite` 대신 `"Lax"`를 넘김
- `maxAge=0`을 무시하므로 `newCookie(..., 0)`으로 삭제용 쿠키 생성 불가

**개선 코드 (Before / After)**

```java
// Before
this(defaultDomain, defaultMaxAge, defaultPath, "Lax", true, true);
return newCookie(name, value, maxAge, false);  // 기본 오버로드
if (maxAge > 0) { c.setMaxAge(maxAge); }
c.setHttpOnly(isHttpOnly);
c.setSecure(isSecure);

// After
this(defaultDomain, defaultMaxAge, defaultPath, defaultSameSite, true, true);
return newCookie(name, value, maxAge, defaultHttpOnly, defaultSecure, null);
c.setMaxAge(maxAge);
c.setHttpOnly(isHttpOnly);
c.setSecure(isSecure);
c.setAttribute("SameSite", defaultSameSite);
```

**기대 효과**: 보안 속성 누락 방지, 만료 의미 정상화, SameSite 정책 일관성

---

## 🚨 [High-4] 클라이언트가 지정한 프록시 헤더를 실제 IP로 신뢰

**대상**: `com.nowone.web.mvc.cm.util.HttpUtil#getRemoteIp` (158–196줄), `#getIp` (205–216줄)

**현재 코드의 문제점**
- 신뢰 프록시 확인 없이 `X-Forwarded-For` 등 헤더를 그대로 사용
- 첫 번째 주소를 무조건 선택 → 인증/감사 로그의 IP 위조 가능
- 이 메서드는 인증 상세·로그인 성공/실패 처리에 사용됨

**개선 코드 (Before / After)**

```java
// Before
ip = request.getHeader("X-Forwarded-For");
if (ip == null || ip.length() == 0 || unKnown.equalsIgnoreCase(ip)) {
    ip = request.getHeader("Proxy-Client-IP");
}

// After
/**
 * 신뢰 프록시 처리는 컨테이너/인프라 설정에서 수행한다.
 * 외부가 전달한 Forwarded 계열 헤더를 여기서 직접 신뢰하지 않는다.
 */
public static String getRemoteIp(HttpServletRequest request) {
    return request == null ? null : request.getRemoteAddr();
}
```

**전제**: 신뢰 프록시 처리는 컨테이너/인프라 설정(예: `ForwardedHeaderFilter` + 신뢰 경계)에서 수행. 단순히 필터를 추가하는 것만으로 신뢰 경계가 해결되지는 않음.

**기대 효과**: IP 위조 방지, 프록시 정책 단일화, 다중 헤더 분기 제거

---

## 🚨 [High-5] 삭제·썸네일 경로에 디렉터리 이탈 검증 없음

**대상**: `now-cm-webmvc-upload/.../controller/abst/AbstractFileUploadController#removeItem` (56–68줄), `AbstractFileDownController#thumbnamilFile` (211–224줄), `#resolveLocalPath` (124–139줄)

**현재 코드의 문제점**
- 삭제·썸네일 경로에 `startsWith(rootPath)` 검증 **없음**
- `normalize()`는 `../`만 정리하고 루트 내부를 보장하지 않음
- 일반 다운로드의 `startsWith` 검사도 심볼릭 링크는 막지 못함
- DB의 저장 키가 정상이라는 전제에 의존 → 메타데이터 오염 시 외부 파일 삭제·노출 위험

**개선 코드 (Before / After)**

```java
// Before — 두 위치
Path targetPath = uploadPath.resolve(storedFilename).normalize();
Files.deleteIfExists(targetPath);

Path targetPath = uploadPath
        .resolve(fileDownInfo.thumbnailPath())
        .toAbsolutePath().normalize();
resource = new FileSystemResource(targetPath);

// After — 공통 경로 검증
static Path resolveExistingFile(Path root, String storageKey) throws IOException {
    Path realRoot = root.toRealPath();
    Path candidate = realRoot.resolve(storageKey).normalize();
    if (!candidate.startsWith(realRoot)) {
        throw new IOException("허용되지 않은 파일 경로입니다.");
    }
    Path realFile = candidate.toRealPath();
    if (!realFile.startsWith(realRoot) || !Files.isRegularFile(realFile)) {
        throw new IOException("허용되지 않은 파일입니다.");
    }
    return realFile;
}
Path targetPath = resolveExistingFile(uploadPath, storedFilename);
Files.delete(targetPath);
```

**기대 효과**: 경로 검증 일관화, 심볼릭 링크를 통한 외부 접근 위험 감소

---

## 🚨 [High-6] 암호화 응답 버퍼가 무제한 (OOM 위험)

**대상**: `com.nowone.web.mvc.cm.http.CmHttpServletResponseWrapper` (19–20줄), `#getBodyAsBytes` (203–205줄), `#writeBack` (247–269줄)

**현재 코드의 문제점**
- 응답을 무제한 `ByteArrayOutputStream`에 저장
- 큰 GraphQL 응답·동시 요청 시 원문 크기의 몇 배 메모리 필요
- 요청에는 5MB 제한, **응답에는 제한 없음**

**개��� 코드 (Before / After)**

```java
// Before
private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

// After
private static final int MAX_RESPONSE_BYTES = 8 * 1024 * 1024;
private final ByteArrayOutputStream buffer = new ByteArrayOutputStream() {
    private void checkCapacity(int additional) {
        if (additional > MAX_RESPONSE_BYTES - size()) {
            throw new IllegalStateException("Response body exceeds configured limit");
        }
    }
    @Override public synchronized void write(int value) {
        checkCapacity(1); super.write(value);
    }
    @Override public synchronized void write(byte[] b, int off, int len) {
        checkCapacity(len); super.write(b, off, len);
    }
};
```

**기대 효과**: 요청별 메모리 상한 확보, OOM 위험 감소. 8MB는 예시 정책값이며 주입 가능하도록 설계 권장.

---

## 🚨 [High-7] 1억 픽셀 이미지의 전체 디코딩 허용 (≈400MB)

**대상**: `now-cm-webmvc-upload/.../FileUploadInfo#createThumbnail` (309–371줄), `MAX_THUMBNAIL_PIXELS` (37줄)

**현재 코드의 문제점**
- 헤더는 디코딩 없이 읽지만, 썸네일 생성은 `Thumbnails.of(File)`로 **원본 전체 디코딩**
- 1억 픽셀 × 4바이트/픽셀 = 단일 이미지 약 **400MB**
- 동시 업로드·디코더 변환 버퍼까지 고려하면 현재 제한은 매우 큼

**개선 코드 (Before / After)**

```java
// Before
private static final long MAX_THUMBNAIL_PIXELS = 100_000_000L;
long pixels = (long) imageInfo.width() * imageInfo.height();
if (pixels > MAX_THUMBNAIL_PIXELS) return null;

// After
private static final long MAX_THUMBNAIL_PIXELS = 16_000_000L;
private static final long MAX_OUTPUT_PIXELS = 1_000_000L;
long sourcePixels = (long) imageInfo.width() * imageInfo.height();
long outputPixels = (long) thumbnailWidth * thumbnailHeight;
if (sourcePixels > MAX_THUMBNAIL_PIXELS || outputPixels > MAX_OUTPUT_PIXELS) return null;
```

**고해상도 원본까지 지원해야 한다면** 단순 제한 완화보다 `ImageReader`의 subsampling을 이용한 축소 디코딩 검토 권장.

**기대 효과**: 이미지 업로드 메모리 폭증 억제, 잘못된 설정의 대형 썸네일 방지

---

## 🚨 [High-8] 비동기 응답 암호화를 `onComplete()`에서 수행 (변환 누락 위험)

**대상**: `com.nowone.web.mvc.cm.filter.impl.CmCryptoHttpFilter#doGraphQLEncrypt` (110–193줄), `#handleCryptoResponse` (74–75줄)

**현재 코드의 문제점**
- `AsyncListener.onComplete()`는 응답 커밋 이후 호출될 수 있어 변환이 너무 늦음
- 이미 commit 시 현재 구현은 암호화 응답을 쓰지 못함
- 리스너를 필터 체인 반환 후 등록 → 완료 시점과 경합 가능
- `onStartAsync()`가 비동 → 재시작된 비동기 사이클 미처리
- 상위 `OncePerRequestFilter`의 기본 동작은 ASYNC 디스패치를 건너뜀

**개선 코드 (Before / After)**

```java
// Before
cmRequest.getAsyncContext().addListener(new AsyncListener() {
    @Override public void onComplete(AsyncEvent e) throws IOException {
        handleCryptoResponse(request, response, cmResponse, EncodeType.BASE64);
    }
});

// After — Spring MVC의 최종 ASYNC 재디스패치에서 완료
@Override protected boolean shouldNotFilterAsyncDispatch() { return false; }

request.setAttribute(CRYPTO_RESPONSE_ATTRIBUTE, cmResponse);
filterChain.doFilter(cmRequest, cmResponse);
if (!cmRequest.isAsyncStarted()) {
    handleCryptoResponse(cmRequest, response, cmResponse, EncodeType.BASE64);
}

// ASYNC 디스패치 선두에서 기존 래퍼 재사용
if (request.getDispatcherType() == DispatcherType.ASYNC
        && request.getAttribute(CRYPTO_RESPONSE_ATTRIBUTE)
            instanceof CmHttpServletResponseWrapper cached) {
    filterChain.doFilter(request, cached);
    if (!request.isAsyncStarted()) {
        handleCryptoResponse(request, response, cached, EncodeType.BASE64);
    }
    return;
}
```

**적용 조건**: 필터를 `REQUEST`·`ASYNC`에 등록, 비동기 처리에서 래퍼가 보존되도록 보장. 성공·예외·타임아웃·재디스패치 각각 검증 필요.

**기대 효과**: 응답 완료 후 쓰기 제거, 암호화 누락/중복 위험 감소

---

## 🚨 [High-9] 암호화 요청 JSON의 구조·타입·필수값 검증 부재

**대상**: `com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoService#decryptGraphQL` (80–106줄), `#decryptParameter` (118–144줄)

**현재 코드의 문제점**
- `operationName`, `variables`, `encData`, `encDataKey`의 타입/필수 여부 미검증
- 누락 시 NPE, 잘못된 타입 시 `ClassCastException`
- 클라이언트 입력 오류가 내부 서버 장애처럼 처리됨

**개선 코드 (Before / After)**

```java
// Before
@SuppressWarnings("unchecked")
Map<String, Object> encDataMap = (Map<String, Object>)
        ((Map<String, Object>) bodyMap.get("variables")).get("encData");
String encData = (String) encDataMap.get(CmParam.ENCRYPT_DATA);
String encDataKey = (String) encDataMap.get(CmParam.ENC_SYM_KEY);

// After
if (!(bodyMap.get("variables") instanceof Map<?, ?> variables))
    throw new InvalidHttpRequestException("variables must be an object");
if (!(variables.get("encData") instanceof Map<?, ?> encDataMap))
    throw new InvalidHttpRequestException("encData must be an object");
String encData = requiredString(encDataMap, CmParam.ENCRYPT_DATA);
String encDataKey = requiredString(encDataMap, CmParam.ENC_SYM_KEY);

private static String requiredString(Map<?, ?> values, String name) {
    if (!(values.get(name) instanceof String value) || value.isBlank())
        throw new InvalidHttpRequestException("Missing field: " + name);
    return value;
}
```

**기대 효과**: NPE/타입 오류 대신 명확한 400 응답, 잘못된 입력 차단

---

## 🚨 [High-10] REST 예외 핸들러가 모든 예외를 500으로 변환

**대상**: `now-cm-webmvc-boot/.../exception/AbstractGlobalRestExceptionHandler#getErrorDTO` (29–32줄), `#processException` (35–41줄)

**현재 코드의 문제점**
- `@ExceptionHandler(Exception.class)`가 모든 예외를 500으로 변환
- `ResponseStatusException(403)`, `BindException`(400)의 원래 HTTP 상태/헤더 손실
- `CmException.errorId`, `statusCode`, 다국어 메시지 계약이 REST 응답에서 무시됨

**개선 코드 (Before / After)**

```java
// Before
@ExceptionHandler({Exception.class})
public ResponseEntity<?> processException(HttpServletRequest req, Exception e) {
    log(e);
    return new ResponseEntity<>(getErrorDTO(req, e), HttpStatus.INTERNAL_SERVER_ERROR);
}

// After — ErrorResponse / CmException의 상태 보존
@ExceptionHandler(Exception.class)
public ResponseEntity<ProblemDetail> processException(HttpServletRequest req, Exception e) {
    log(e);
    HttpStatusCode status = switch (e) {
        case BindException ignored -> HttpStatus.BAD_REQUEST;
        case ErrorResponse error -> error.getStatusCode();
        default -> HttpStatus.INTERNAL_SERVER_ERROR;
    };
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, safeMessage(e, req));
    problem.setProperty("errorId", CmErrorCode.SERVER_ERROR.getErrorId());
    return ResponseEntity.status(status).body(problem);
}
```

**마이그레이션 제약**: 기존 API는 `CmmDTO.Response`를 유지하면서 상태 처리부터 개선하는 것이 안전. 신규 API는 ProblemDetail로 분리.

**기대 효과**: HTTP 상태·헤더 보존, RFC 9457 ProblemDetail, 4xx/5xx 구분

---

## 🚨 [High-11] 내부 예외 메시지를 응답에 그대로 노출 (정보 누출)

**대상**: `AbstractExceptionHandler#i18n` (29–30줄), `AbstractGlobalRestExceptionHandler#getErrorDTO` (29–32줄), `AbstractTemplateHtmlHttpAction#errorHtml` (188–194줄), `AbstractTemplateHttpService#errorHtml` (191–197줄)

**현재 코드의 문제점**
- `getMessage()`/`getLocalizedMessage()`를 그대로 노출
- SQL, 파일 경로, 라이브러리 상세 정보가 포함될 수 있음
- `getLocalizedMessage()`는 i18n을 대체하지도 않음
- 메시지가 null인 예외에는 사용자 안내가 없음

**개선 코드 (Before / After)**

```java
// Before
public String i18n(Exception e, HttpServletRequest req) { return e.getLocalizedMessage(); }
model.addAttribute("errorMsg", e.getMessage());

// After
protected String safeMessage(Exception e, HttpServletRequest request) {
    String fallback = "요청 처리 중 오류가 발생했습니다.";
    if (!(e instanceof CmException cm) || cm.getMsgId() == null || cm.getMsgId().isBlank())
        return fallback;
    try {
        String translated = messageService.i18n(cm, request);
        return (translated == null || translated.isBlank()) ? fallback : translated;
    } catch (NoSuchMessageException ex) { return fallback; }
}
```

**기대 효과**: 내부 구현 정보 노출 방지, 일관된 i18n, 진단 정보 책임 분리

---

# 6. MEDIUM 항목 상세

## ⚠️ [Med-1] 원본 저장 후 분석·DB 저장 실패 시 고아 파일

**대상**: `FileUploadInfo#from` (239–261줄), `AbstractFileUploadController#uploadFile` (114–122줄), `#uploadAttach` (135–143줄)

**현재 코드의 문제점**
- 원본 저장 → 이미지 분석 → 썸네일 생성 → 메타데이터 저장 순서
- 이미지 헤더 분석 예외 시 저장된 원본이 남음
- `saveUpload()`/`saveAttach()` 실패 시 원본·썸네일이 남음
- 파일시스템과 DB는 일반 `@Transactional`로 함께 롤백되지 않음

**개선 코드 (After)**

```java
try {
    FileInfo fileInfo = saveUpload(uploadInfo, request);
    return ResponseEntity.status(HttpStatus.CREATED)
            .body(Map.of("fileOid", fileInfo.fileOid()));
} catch (RuntimeException failure) {
    for (Path artifact : new Path[]{uploadInfo.thumbnailPath(), uploadInfo.targetPath()}) {
        if (artifact == null) continue;
        try { Files.deleteIfExists(artifact); }
        catch (IOException | RuntimeException e) { failure.addSuppressed(e); }
    }
    throw failure;
}
```

**기대 효과**: 고아 파일 감소, 정리 실패 원인 보존

---

## ⚠️ [Med-2] 세 엔드포인트가 같은 URL 설정 키 공유

**대상**: `DefaultFileUploadController` (32, 43–46, 66–69줄)

**현재 코드의 문제점**
- 기본값은 다르지만 `now.url.upload.url`을 설정하면:
  - 업로드와 첨부의 POST 매핑이 동일해져 **매핑 충돌** 가능
  - DELETE URL에 `{itemOid}`가 없어질 수 있음

**개선 코드 (Before / After)**

```java
// Before — 모두 ${url.upload.url} 사용
@DeleteMapping(value = "${url.upload.url:/api/upload/{itemOid}}", ...)

// After — 키 분리
@DeleteMapping(value = "${url.upload.delete:/api/upload/{itemOid}}", ...)
@PostMapping(value = "${url.upload.file:/api/upload}", consumes = MULTIPART_FORM_DATA_VALUE, ...)
@PostMapping(value = "${url.upload.attach:/api/attach}", consumes = MULTIPART_FORM_DATA_VALUE, ...)
```

**기대 효과**: 설정 변경 시 매핑 충돌 제거. 기존 설정 키의 마이그레이션 안내 필요.

---

## ⚠️ [Med-3] 원격 저장소 다운로드도 로컬 파일 존재 검사를 먼저 수행

**대상**: `AbstractFileDownController#getInputStream` (142–150줄)

**개선 코드 (Before / After)**

```java
// Before
Path targetPath = resolveLocalPath(fileDownInfo);  // LOCAL 아닌데도 실행
String storageType = fileDownInfo.storageType();
if ("LOCAL".equalsIgnoreCase(storageType)) return Files.newInputStream(targetPath);
return getStreamAction(storageType).perform(fileDownInfo);

// After
String storageType = fileDownInfo.storageType();
if ("LOCAL".equalsIgnoreCase(storageType)) {
    Path targetPath = resolveLocalPath(fileDownInfo);
    return Files.newInputStream(targetPath);
}
return getStreamAction(storageType).perform(fileDownInfo);
```

**기대 효과**: 저장소 추상화 정상화, 원격 다운로드의 불필요한 I/O 제거

---

## ⚠️ [Med-4] DTO 바인딩 오류 무시 + mass assignment 위험 (3곳 중복)

**대상**: `AbstractTemplateHttpService#bindToDTO` (305–315줄), `AbstractTemplateHtmlHttpAction#bindToDTO` (269–279줄), `AbstractTemplateRestHttpAction#bindToDTO` (114–124줄)

**현재 코드의 문제점**
- 타입 변환 실패 시 `BindingResult` 미확인 → 부분 바인딩된 DTO가 정상 입력으로 사용됨
- 허용 필드 목록 없음 → mass assignment 위험

**개선 코드 (After)**

```java
static <T> T bindInput(HttpServletRequest req, Supplier<T> factory,
        String... allowedFields) throws BindException {
    if (allowedFields.length == 0)
        throw new IllegalArgumentException("허용 필드를 지정해야 합니다.");
    T target = factory.get();
    WebDataBinder binder = new WebDataBinder(target);
    binder.setAllowedFields(allowedFields);
    binder.bind(new ServletRequestParameterPropertyValues(req));
    if (binder.getBindingResult().hasErrors())
        throw new BindException(binder.getBindingResult());
    return target;
}
```

**기대 효과**: 입력 오류 명시적 처리, mass assignment 차단, 3곳 중복 제거

---

## ⚠️ [Med-5] 조회·삭제만 해도 세션 생성 + 공유 Map 직접 변경

**대상**: `AbstractHttpParamService#isExist` (50–56줄), `#get` (155–180줄), `#remove` (136–151줄), `#addParamMap` (238–252줄)

**개선 코드 (Before / After)**

```java
// Before
Object obj = request.getSession().getAttribute(name);  // 세션 생성

// After
HttpSession session = request.getSession(false);
return session != null && session.getAttribute(name) != null;
```

**Map 변경은**: 동일 세션에 한정해 세션별 mutex로 **읽기→복사→변경→저장**을 원자적으로 처리하거나 동시성 안전한 저장 계약으로 변경 권장. 전역 `synchronized`는 피할 것.

**기대 효과**: 불필요한 세션 생성 감소, 동시 요청의 데이터 유실·손상 위험 감소

---

## ⚠️ [Med-6] GET 파라미터 직접 파싱 — 인코딩된 이름 처리 실패

**대상**: `AbstractHttpParamService#saveGetParam` (324–365줄)

**개선 코드 (Before / After)**

```java
// Before
for (String param : queryString.split("&")) {
    String key = param.split("=")[0];
    getKeys.add(key.trim());
}

// After
Charset queryCharset = StandardCharsets.UTF_8;
for (String parameter : queryString.split("&")) {
    if (parameter.isEmpty()) continue;
    int separator = parameter.indexOf('=');
    String encodedName = separator < 0 ? parameter : parameter.substring(0, separator);
    getKeys.add(URLDecoder.decode(encodedName, queryCharset));
}
```

**기대 효과**: 인코딩된 파라미터 이름 처리, 잘못된 이전 파라미터 재사용 방지

---

## ⚠️ [Med-7] 요청 Wrapper InputStream이 배열 읽기를 바이트별로 처리

**대상**: `CmHttpServletRequestWrapper#getInputStream` (314–344줄)

**개선 코드 (After)**

```java
@Override public int read() { return bais.read(); }
@Override public int read(byte[] bytes, int offset, int length) {
    return bais.read(bytes, offset, length);
}
@Override public long skip(long count) { return bais.skip(count); }
```

**기대 효과**: 배열 단위 복사 활용, JSON 파서 본문 읽기 오버헤드 감소

---

## ⚠️ [Med-8] 파라미터 Map 불변성이 배열까지 보호 못함

**대상**: `CmHttpServletRequestWrapper#getParameterMap` (169–171줄), `#getParameterValues` (180–187줄), `#setParameter` (209–211줄), 생성자 (77–79줄)

**개선 코드 (After)**

```java
@Override public Map<String, String[]> getParameterMap() {
    return Collections.unmodifiableMap(copyParameterMap(params));
}
@Override public String[] getParameterValues(String name) {
    String[] values = params.get(name);
    return values == null || values.length == 0 ? null : values.clone();
}
public void setParameter(String name, String[] values) {
    if (name == null || values == null || values.length == 0) return;
    params.put(name, values.clone());
}
```

**기대 효과**: 외부 변경에 의한 숨은 부작용 제거, 요청 검증 후 값 변경 위험 감소

---

## ⚠️ [Med-9] 동일 이름 쿠키 중복으로 필수 쿠키 존재 검사 오류

**대상**: `CmCookieService#isExist(List, Cookie[])` (683–706줄)

**현재 코드의 문제점**
- 필수 쿠키가 `[A, B]`인데 요청에 `[A, A]`만 있어도 참
- `List.contains()` 반복은 O(쿠키 수 × 필수 이름 수)

**개선 코드 (Before / After)**

```java
// Before — 카운트 기반 (중복 통과)
int count = 0;
for (Cookie c : cookies) {
    if (cookieNames.contains(c.getName())) count++;
}

// After — Set 차감
Set<String> missing = new HashSet<>(cookieNames);
for (Cookie cookie : cookies) {
    missing.remove(cookie.getName());
    if (missing.isEmpty()) return true;
}
return false;
```

**기대 효과**: 중복 쿠키에 대한 정확한 검사, 평균 O(N+M)

---

## ⚠️ [Med-10] 두 템플릿 기반 클래스에 화면 정책 중복

**대상**: `AbstractTemplateHttpService` (51–102, 113–132, 191–205, 378–423줄), `AbstractTemplateHtmlHttpAction` (48–99, 110–129, 188–202, 319–364줄)

**개선 코드 (After)**

```java
final class TemplateResolver {
    private static final String DEFAULT_PAGE = "ttpl.admin.index";
    private static final String CONTENT_FRAGMENT = " :: frag-content";
    private final HttpModelService modelService;
    String resolve(String pageId, boolean fragment) {
        String key = StringCheck.isEmpty(pageId) ? DEFAULT_PAGE : pageId;
        String view = modelService.getProperty(key, null);
        return fragment ? view + CONTENT_FRAGMENT : view;
    }
}
```

**기대 효과**: 하드코딩 정책과 중복의 단일화. 기존 `getTemplate()` 등 protected hook은 얇은 위임 메서드로 유지해 하위 클래스 호환성 보존.

---

## ⚠️ [Med-11] ScopedValue 처리의 이중 래핑 + MDC 전체 삭제

**대상**: `CmRequestContextTaskDecorator#decorate` (15–39줄), `CmRequestContextFilter#doFilterInternal` (47–65줄)

**개선 코드 (After)**

```java
// TaskDecorator
return () -> {
    Map<String, String> previous = MDC.getCopyOfContextMap();
    try {
        if (mdcMap == null) MDC.clear(); else MDC.setContextMap(mdcMap);
        ScopedValue.where(CmScopedHelper.CTX, ctx).run(task);
    } finally {
        if (previous == null) MDC.clear(); else MDC.setContextMap(previous);
    }
};

// Filter (예외 타입 보존)
try {
    ScopedValue.where(CmScopedHelper.CTX, cmCtx).call(() -> {
        filterChain.doFilter(request, response); return null;
    });
} catch (IOException | ServletException e) { throw e; }
```

**기대 효과**: 중첩 문맥 보존, 스레드 재사용 안전성, 예외 타입 유지

---

## ⚠️ [Med-12] ErrorAttributes가 모든 오류 상태를 BAD_REQUEST로 덮어씀

**대상**: `AbstractCmErrorAttributes` (20–27, 42–57줄)

**개선 코드 (Before / After)**

```java
// Before
private HttpStatus status = HttpStatus.BAD_REQUEST;
map.put("status", getStatus());

// After — 요청별 상태 보존
@Override public Map<String, Object> getErrorAttributes(WebRequest req, ErrorAttributeOptions opt) {
    Map<String, Object> attributes = super.getErrorAttributes(req, opt);
    attributes.put("message", "요청 처리 중 오류가 발생했습니다.");
    return attributes;
}
```

**기대 효과**: 요청별 실제 오류 상태 보존, 요청 간 간섭 제거

---

## ⚠️ [Med-13] `@Value` 6개보다 검증 가능한 `ConfigurationProperties`가 적합

**대상**: `AbstractCommonBeanConfig` (21–38줄), `cmCookieService` (44–55줄)

**개선 코드 (After)**

```java
@Validated
@ConfigurationProperties(prefix = "nowone.cookie.default")
public record CookieProperties(
        @DefaultValue("localhost") String domain,
        @DefaultValue("/") @NotBlank String path,
        @DefaultValue("Lax") @Pattern(regexp = "(?i:Strict|Lax|None)") String sameSite,
        @DefaultValue("-1") @Min(-1) int maxAge,
        @DefaultValue("true") boolean httpOnly,
        @DefaultValue("true") boolean secure) {
    @AssertTrue(message = "SameSite=None은 Secure=true가 필요합니다.")
    public boolean isSameSiteSecure() { return !"None".equalsIgnoreCase(sameSite) || secure; }
}
```

**필요 의존성**: `org.springframework.boot:spring-boot-starter-validation`

**기대 효과**: 설정 불변성, 조기 오류 발견, SameSite 검증

---

## ⚠️ [Med-14] `ConfigurationProperties` Map을 직접 노출·보관

**대상**: `HttpActionUrlNameProperties` (8–20줄)

**개선 코드 (After)**

```java
@Validated
@ConfigurationProperties(prefix = "http-action")
public record HttpActionUrlNameProperties(
        Map<@NotBlank String, @NotBlank String> urlMapping) {
    public HttpActionUrlNameProperties {
        urlMapping = urlMapping == null ? Map.of() : Map.copyOf(urlMapping);
    }
}
```

**기대 효과**: 라우팅 설정 변경 차단, getter/setter 제거, 잘못된 매핑 조기 발견

---

## ⚠️ [Med-15] `int` 곱셈 오버플로 + 시간 비교 부정확

**대상**: `AbstractWebmvcFilter#isValidData` (93–105줄)

**개선 코드 (Before / After)**

```java
// Before
if (DateUtil.currentTime() > genTime + dataValidTime * 1000) return false;

// After — long 변환 (24.9일 초과 시 오버플로 방지)
return dataValidTime < 1
        || DateUtil.currentTime() <= genTime + dataValidTime * 1000L;
```

**기대 효과**: 약 24.9일 초과 시 오버플로 방지, 시간 비교 의도 명확화

---

# 7. LOW 항목 상세

## 🟢 [Low-1] `getParam()`이 실제 요청 값을 버림 (빈 if 본문)

**대상**: `com.nowone.web.mvc.cm.http.CmWebMvcRequest#getParam` (63–69줄)

**현재 코드의 문제점**
- `if (value != null) {}` 빈 본문 → 항상 extraParams만 조회, 실제 요청 파라미터 손실

**개선 코드 (Before / After)**

```java
// Before
String value = getParameter(name);
if (value != null) {}
return getExtraParam(name);

// After
String value = getParameter(name);
return value != null ? value : getExtraParam(name);
```

**기대 효과**: 존재하는 요청 값 손실 방지, 파라미터 우선순위 명시

---

## 🟢 [Low-2] AJAX 판별 정규식 + Content-Disposition 수동 파싱

**대상**: `HttpUtil#isAjax` (100–108줄), `#getUploadCount` (125–148줄)

**개선 코드 (After)**

```java
// AJAX 판별
if (accept != null && accept.toLowerCase(Locale.ROOT)
        .contains(MediaType.APPLICATION_JSON_VALUE)) return true;

// 업로드 카운트
return Math.toIntExact(request.getParts().stream()
        .map(Part::getSubmittedFileName)
        .filter(n -> n != null && !n.isEmpty()).count());
```

**기대 효과**: 정규식 컴파일 제거, Servlet 표준 API 기반 안정성

---

## 🟢 [Low-3] `getLogoutUrl()`이 `loginUrl`을 반환 (기능 결함)

**대상**: `AbstractHttpModelService#getLogoutUrl` (109–112줄)

**개선 코드 (Before / After)**

```java
// Before
@Override public String getLogoutUrl() { return loginUrl; }

// After
@Override public String getLogoutUrl() { return logoutUrl; }
```

**기대 효과**: 로그아웃 이동 오류 수정

---

## 🟢 [Low-4] `getExtJsVersion` 지연 초기화 + 동시성 안전성 부족

**대상**: `AbstractHttpModelService#getExtJsVersion` (176–190줄), `#getVersionInfo` (194–205줄), `#getPropInfo` (209–217줄)

**개선 코드 (After)**

```java
// final + 생성자 초기화
this.extJsVersionMap = StringCheck.isNotEmpty(extJsVersion)
        ? Collections.unmodifiableMap(new HashMap<>(JsonUtil.toStringMap(extJsVersion)))
        : Map.of();
this.versionInfoMap = Map.of(
        "extJsVersion", extJsVersionMap,
        "mainJsVersion", mainJsVersion,
        "mainFileVersion", mainFileVersion);
this.propInfoMap = Map.of("checkGQLEnc", encGql);
```

**기대 효과**: 중복 초기화 제거, 안전한 게시, 잘못된 설정 기동 시 검출

---

## 🟢 [Low-5] `instanceof` 패턴 / `Map.forEach` / Sequenced Collections 적용 가능

**대상**: `AbstractExceptionHandler#getLogMsg` (65–68줄), `HtmlActionRegistry` (16–18줄), `RestActionRegistry` (17–19줄), `AbstractCacheConfig#defaultCacheManager` (28–31줄), `AbstractWebmvcFilter#isExcludeUrl` (75–81줄), `CmCookieService#isExist` (688–689줄)

**개선 코드 (Before / After)**

```java
// Before
if (e instanceof CmException) {
    nowErrMsg += " errorId:" + ((CmException) e).getErrorId();
}
for (String name : map.keySet()) { this.register(name, map.get(name)); }

// After
if (e instanceof CmException cm) {
    nowErrMsg += " errorId:" + cm.getErrorId();
}
map.forEach(this::register);
return excludeUrlList.stream()
        .anyMatch(pattern -> antPathMatcher.match(pattern, url));
return this.isExist(cookieNames.getFirst(), cookies);  // size == 1 조건
```

**기대 효과**: 캐스팅·조회 중복 제거, JDK 25 API 활용, 의도 표현 개선

---

## 🟢 [Low-6] Record 전환 후보

| 후보 | 위치 | 변환 설명 |
|---|---|---|
| `HttpActionUrlNameProperties` | boot L8–20 | 가변 설정 → 방어적 `Map.copyOf`를 수행하는 `record` |
| `CmWebMvcExchange` | webmvc L7–55 | 두 참조를 보관 → 기존 인터페이스 getter·위임 메서드를 유지하는 `record` |

**기대 효과**: boilerplate 제거, 불변성 명시

**전환 제외 대상**: `CmHttpServletRequestWrapper`, `CmHttpServletResponseWrapper` (Servlet wrapper 상속 + 가변 재작성 동작 필요)

---

## 🟢 [Low-7] Reader 소비 지점의 종료 책임 불명확

**대상**: `AbstractHttpDataCryptoService#decryptGraphQL` (75–76줄)

**개선 코드 (After)**

```java
try (BufferedReader reader = request.getReader()) {
    body = readerToString(reader);
}
```

**기대 효과**: Reader 소유권과 수명 명확화. `readerToString(Reader)` 헬퍼는 caller-owned Reader를 받으므로 내부에서 임의로 close하지 않음.

---

## 🟢 [Low-8] `AuditFlusher`는 stub 상태

**대상**: `com.nowone.web.mvc.cm.ctx.AuditFlusher#flush` (10–23줄)

**현재 코드의 문제점**
- 실행되는 코드는 tenant ID를 `userId` 변수에 담는 것뿐
- 실제 감사 로그·이벤트 배출은 모두 주석
- tenant ID를 사용자 ID로 취급하는 잘못된 의미

**개선 코드 (After)**

```java
public void flush(CmRequestContext ctx, int status) {
    logger.info("[AUDIT] requestId={} tenantId={} status={}",
            ctx.getRequestId(), ctx.getTenantId(), status);
    String event;
    while ((event = ctx.events.poll()) != null) {
        logger.info("[AUDIT] requestId={} tenantId={} event={}",
                ctx.getRequestId(), ctx.getTenantId(), event);
    }
}
```

**기대 효과**: 메서드 이름과 실제 동작 일치, tenant/user 의미 혼동 제거. 위 코드는 로깅 제안이며 내구성 있는 감사 저장소 구현이 아님 — 요구되지 않으면 stub와 주석을 제거하는 편이 단순.

---

# 8. 추가 탐색 결과

## 8.1 50줄 초과 메서드

| 메서드 | 위치 | 줄 수 | 권장 분리 |
|---|---:|---:|---|
| `CmCryptoHttpFilter#doGraphQLEncrypt` | 110–193 | 84 | 요청 복호화 / 응답 캡처 / 비동기 완료 정책 |
| `FileUploadInfo#createThumbnail` | 309–371 | 63 | 크기 검증 / 경로 결정 / 이미지 변환 |
| `AbstractFileStreamController#streamMedia` | 66–135 | 70 | 전체 응답 / Range 해석 / 부분 응답 |

## 8.2 N+1·DB/JPA
- 대상 모듈에서 직접적인 `JpaRepository`, `EntityManager`, JPA 쿼리 **확인되지 않음**
- `AbstractHttpModelService#getMenu()`는 페이지마다 `menuNodeService.getList(params)` 수행 → 반복 비용 후보이나 단독 N+1은 아님
- 메뉴 캐싱 추가 시 회사·사용자·권한 버전·언어 등 영향 요소와 무효화 정책 필요. 사용자 구분 없는 전역 캐시는 권한 노출 위험

## 8.3 자원 누수·락·중복 인코딩
- `FileUploadInfo`의 Multipart 입력, `ImageInputStream`, `ImageReader.dispose()`는 적절히 정리됨
- 다운로드·Range 스트림은 try-with-resources 또는 실패 시 close 존재
- **명백한 파일 스트림 미반납은 발견되지 ���음**
- 대상 모듈에서 과도한 `synchronized`·명시적 락은 발견되지 않음 — 오히려 **세션 Map의 동시 변경**이 문제
- 별도의 중복 Base64 구현은 확인되지 않음. URL 생성·경로 처리·multipart 판별·DTO 바인딩의 중복이 더 뚜렷함
- 응답 전송 시 `writeBack()`의 `buffer.toByteArray()`는 다음처럼 **전체 크기 복사 없이** 변경 가능 (6번의 메모리 제한과 별개)

```java
flushInternalBuffer();
HttpServletResponse response = (HttpServletResponse) getResponse();
if (!response.isCommitted()) response.setContentLength(buffer.size());
ServletOutputStream output = response.getOutputStream();
buffer.writeTo(output);
output.flush();
```

## 8.4 Deprecated API 사용 현황
- 활성 `@Deprecated` 선언, `javax.servlet`, `WebMvcConfigurerAdapter`, `WebSecurityConfigurerAdapter` 사용 **모두 없음**
- `jakarta.servlet.*` 사용, Boot 4 패키지 사용 확인
- `AntPathMatcher`, `ResourceBundleMessageSource`는 Deprecated로 분류하지 않음

## 8.5 catch (Exception …) 분포 — 총 15개

| 위치 | 처리 |
|---|---|
| `CmHttpServletResponseWrapper:119` | UTF-8 fallback — **무관측** |
| `CmRequestContextFilter:59` | 이중 RuntimeException 래핑 |
| `CmCryptoHttpFilter:187` | ServletException 변환 (타입 변경) |
| `AbstractTemplateRestHttpAction:122/189` | BindingResult 미확인 / 로그 후 재던지기 |
| `AbstractTemplateHtmlHttpAction:277/387/419` | BindingResult 미확인 / 최종 오류 뷰 |
| `AbstractHttpParamService:89/124/214` | **실패 삼킴**, stack trace 없음 |
| `AbstractTemplateHttpService:313/459/491/516` | BindingResult 미확인 / 로그 후 재던지기 |

**판정**: 광범위 catch가 모두 결함은 아님. 최종 오류 응답 경계에서는 합리적일 수 있으므로 실제 동작과 함께 관리.

## 8.6 직접 null 반환 메서드 — 15개
- **정상 조회 부재**: `getParameter`, `getParameterValues`, `getCookie`, `getCookieValue`, `getValue`, `getCache`, `get`, `getMap`, `getParamMap`, `getParamMapValue`
- **미구현 stub** (명시적 처리 필요): `AbstractErrorHttpService#errorRedirect`, `#userLock`, `#accessDenied`, `AbstractHtmlHttpAction#doGet/doPost`

권장 기준: 조회 부재 → `@Nullable` 또는 자체 API의 `Optional` 보조 / 뷰·응답 생성 → 명시적 non-null / 파싱 실패 → 예외 또는 명시적 복구 정책 / Servlet override → null 계약 유지

---

# 9. 우선 작업 권장 순서

| 단계 | 항목 | 이유 |
|---|---|---|
| 1 | **High-1** 권한 필터 반전 | fail-open 보안 결함, 즉시 위험 |
| 2 | **High-2** 필드 가림 NPE | REST 액션 전역에 영향 |
| 3 | **High-3** 쿠키 정책 미반영 | 인증 쿠키 보안 결함 |
| 4 | **High-5/6/7** 경로·버퍼·이미지 | OOM·외부 파일 접근 위험 |
| 5 | **High-9/10/11** 예외 처리 일관성 | 보안·관측성 결함 |
| 6 | **Medium-4** DTO 바인딩 | mass assignment 차단 |
| 7 | **Medium-2/3** 업로드 매핑/원격 다운로드 | 설정 충돌·저장소 추상화 |
| 8 | Low 항목들 | 코드 품질·Modern API |

각 단계는 **별도 태스크 브랜치**(`local/task{N}`)로 진행하되, 단계별 완료 보고서(`task_m100_{N}_stage{X}.md`) 작성 → 작업지시자 승인 → 다음 단계 진행 흐름을 따른다.

---

# 10. 부록

## 10.1 검증 방법
- 본 분석은 **소스 정적 점검** 결과
- 의존성 전체의 Deprecated 호출 0건은 컴파일러 경고(`-Xlint:deprecation`)로 별도 검증 필요
- 성능 효과는 코드 구조에 근거한 **예상치**이며, 측정이 아님
- High-8(비동기 암호화)은 컨테이너 통합 테스트 후 설계 변경 적용 권장

## 10.2 후속 조치 (제안)
1. GitHub Issue 등록: 각 High 항목별 개별 이슈 또는 통합 이슈
2. 작업지시자 승인 후 `aiworks/plans/task_m{번호}_{이슈번호}.md` 수행 계획서 작성
3. 구현 계획서(`task_m{번호}_{이슈번호}_impl.md`) — 최소 3단계, 최대 6단계
4. 단계별 진행 → `_stage{N}.md` → 승인 → 다음 단계
5. 모든 단계 완료 시 최종 보고서 `_report.md` → 승인 → `git merge local/devel → devel`

## 10.3 참고 문서
- `docs/manual/architecture.md` — 전체 아키텍처
- `docs/architecture/webui.md` — UI 아키텍처
- `AGENTS.md` — 워크플로우·문서 규칙

---

> **본 문서는 분석·제안 단계이며 실제 소스 수정은 포함하지 않는다.**
> 코드 수정이 필요한 경우 작업지시자의 승인을 거쳐 위 10.2 절차에 따라 진행한다.
