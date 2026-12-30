# 구현 계획서 - now-cm-web-http-client → java.net.http.HttpClient 마이그레이션 — #66

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #66 |
| 수행 계획서 | `aiworks/plans/task_m100_66.md` |
| 작업 브랜치 | `local/task66` |
| 단계 수 | 2 |
| 의존성 | JDK 25 (이미 `java.net.http.HttpClient` 지원) |

## 2. 단계별 산출물

### Stage 1: HttpClient 마이그레이션 + Result record + 단위 테스트 + 영향 컨슈머 빌드

**범위**

1. `HttpUrlConnService.java` — 내부 구현을 `java.net.http.HttpClient`로 전면 교체
   - 필드: `private final HttpClient httpClient;`
   - SSL 컨텍스트 인스턴스화 (H-1 해결): `HttpClient.builder().sslContext(sslContext)`
   - `HttpsURLConnection.setDefault*` 호출 0건
   - `callHttp(...)` 본문: `HttpClient.send(HttpRequest, BodyHandlers.ofString(...))`
   - 자원 해제: `BodyHandlers`가 내부 자원 관리, try/catch만 적용 (try-with-resources 불필요)
   - SLF4j logger 통합 (H-4 해결): `e.printStackTrace()` → `log.error(...)`
   - `disableSslVerification()`는 Gradle `if (!project.hasProperty('allowInsecure'))` 가드로 운영 빌드에서 메서드 자체를 제거 (또는 dev-only profile 분리)

2. `HttpUrlConnService.Result` — record로 ��환 (H-5 해결)
   - `public record Result(int httpStatusCode, String content, Map<String, List<String>> headerMap, List<String> cookies, Object data)`
   - compact constructor에서 `Map.copyOf`/`List.copyOf`로 방어적 복사
   - 기존 4-인자 생성자 호환: `(int, String, Map, List)` 위임 오버로드
   - `setData`/`changeContent`는 제거(또는 deprecate). 사용��� grep 결과에 따라 결정.

3. `ClientRequest.java` — 방어적 복사 적용
   - `ClientRequest(Builder)` 생성자에서 `Map.copyOf(...)` 사용. null 가드 후 `Map.of()` fallback.
   - 3개 필드 모두 적용: paramMap, headerMap, cookieMap

4. `DOSSLSocketFactory.java` — 옵션 A(제거) 또는 옵션 B(전환) 결정
   - 사전 확인: 전체 모듈에서 `DOSSLSocketFactory` 사용처 grep
   - 사용처 0건 → 옵션 A(파일 삭제)
   - 사용처 존재 → 옵션 B(`final` + eager init + `static` helper)

5. `build.gradle` (`now-cm-web-http-client`) — 운영 빌드에서 `disableSslVerification` 제외
   - `if (!project.hasProperty('allowInsecure'))` 조건부 컴파일
   - 또는 `compileJava { exclude ... }` 패턴

6. `now-cm-web-http-client/src/test/java/...` (신규 디렉토리) — 단위 테스트 6건+
   - `HttpUrlConnServiceTest`
     - TC1: GET 정상 호출 → 200 응���
     - TC2: POST 정상 호출 → 200 응답
     - TC3: 4xx/5xx 응답 처리 (status code 보존)
     - TC4: SSL 인스턴스 격리 (두 HttpClient ��스턴스가 다른 SSLContext)
     - TC5: `Result` record 방어적 복사 (headerMap/cookies 외부 변조 불가)
     - TC6: `disableSslVerification`이 `-PallowInsecure` 미지정 시 호출 불가 또는 컴파�� 제외
   - `ClientRequestTest`
     - TC7: `ClientRequest` 방어적 복사 (paramMap/headerMap/cookieMap 외�� 변조 불가)
   - 테스트 서버: `com.sun.net.httpserver.HttpServer` (외부 의존성 없음)

7. 영향 컨슈머 빌드 검증
   - `./gradlew :now-cm:now-cm-client:build -x test`
   - `./gradlew :now-cm:now-cm-crypto-bc:build -x test`
   - 시그니처 호환 확인: 0건 컴파일 실패

8. `aiworks/working/task_m100_66_stage1.md` — 단계별 완료 보고서

**Before/After 코드 스케치**

```java
// HttpUrlConnService.java Before (요약)
public class HttpUrlConnService {
    private String encoding = "UTF-8";
    private int timeOut = 60000;
    // ... 6개 생성자 ...

    public Result call(ClientRequest request) throws IOException {
        // ... callHttp → HttpURLConnection 기반
    }

    protected Result callHttp(...) throws IOException {
        HttpURLConnection conn = null;
        try {
            // ... getInputStream, BufferedReader, finally close
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
```

```java
// HttpUrlConnService.java After (요약)
public final class HttpUrlConnService {
    private static final Logger log = LoggerFactory.getLogger(HttpUrlConnService.class);
    private static final String DEFAULT_ENCODING = "UTF-8";
    private static final String DEFAULT_TLS_PROTOCOL = "TLSv1.2";

    private final HttpClient httpClient;
    private final int timeOut;
    private final String encoding;

    public HttpUrlConnService() { this(60_000, DEFAULT_ENCODING); }
    public HttpUrlConnService(int timeOut) { this(timeOut, DEFAULT_ENCODING); }
    public HttpUrlConnService(int timeOut, String encoding) {
        this.timeOut = timeOut;
        this.encoding = encoding == null || encoding.isBlank() ? DEFAULT_ENCODING : encoding;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeOut))
                .version(HttpClient.Version.HTTP_2)
                .build();
    }

    public Result call(ClientRequest request) throws IOException {
        HttpRequest httpRequest = buildHttpRequest(request);
        try {
            HttpResponse<String> response = httpClient.send(httpRequest,
                    HttpResponse.BodyHandlers.ofString(encoding));
            return new Result(
                    response.statusCode(),
                    response.body(),
                    response.headers().map(),
                    response.headers().allValues("Set-Cookie"));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("HTTP call interrupted", e);
        }
    }

    private HttpRequest buildHttpRequest(ClientRequest request) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(request.getUrl()))
                .timeout(Duration.ofMillis(timeOut));
        if (request.getHeaderMap() != null) {
            request.getHeaderMap().forEach(builder::header);
        }
        if (request.getCookieMap() != null) {
            builder.header("Cookie", buildCookieString(request.getCookieMap()));
        }
        String content = request.getContent() != null
                ? request.getContent()
                : buildParamString(request.getParamMap());
        if (content != null) {
            builder.header("Content-Type", request.getContentType() != null
                    ? request.getContentType() : "application/x-www-form-urlencoded");
            builder.method(request.getMethod(), HttpRequest.BodyPublishers.ofString(content, Charset.forName(encoding)));
        } else {
            builder.method(request.getMethod(), HttpRequest.BodyPublishers.noBody());
        }
        return builder.build();
    }

    public record Result(int httpStatusCode, String content,
                         Map<String, List<String>> headerMap,
                         List<String> cookies, Object data) {
        public Result {
            headerMap = headerMap == null ? Map.of() : Map.copyOf(headerMap);
            cookies = cookies == null ? List.of() : List.copyOf(cookies);
        }
        public Result(int code, String content, Map<String, List<String>> h, List<String> c) {
            this(code, content, h, c, null);
        }
    }
}
```

```java
// ClientRequest.java Before
private ClientRequest(Builder builder) {
    this.paramMap = builder.paramMap;   // 참조 그대로
    this.headerMap = builder.headerMap;
    this.cookieMap = builder.cookieMap;
}

// ClientRequest.java After
private ClientRequest(Builder builder) {
    this.url = builder.url;
    this.method = builder.method;
    this.contentType = builder.contentType;
    this.content = builder.content;
    this.paramMap = builder.paramMap == null ? Map.of() : Map.copyOf(builder.paramMap);
    this.headerMap = builder.headerMap == null ? Map.of() : Map.copyOf(builder.headerMap);
    this.cookieMap = builder.cookieMap == null ? Map.of() : Map.copyOf(builder.cookieMap);
}
```

**완료 기준**

- [ ] `./gradlew :now-cm:now-cm-web-http-client:compileJava` 성공
- [ ] `./gradlew :now-cm:now-cm-web-http-client:test` 6건+ 통과
- [ ] `./gradlew :now-cm:now-cm-client:build -x test` 성공
- [ ] `./gradlew :now-cm:now-cm-crypto-bc:build -x test` 성공
- [ ] `grep "HttpURLConnection" now-cm-web-http-client/src/main` 0건
- [ ] `grep "HttpsURLConnection" now-cm-web-http-client/src/main` 0건
- [ ] `grep "HttpsURLConnection.setDefault" now-cm-web-http-client/src/main` 0건
- [ ] `grep "printStackTrace" now-cm-web-http-client/src/main` 0건
- [ ] `Result` 클래스가 `record` 키워드로 선언됨
- [ ] `ClientRequest`가 `Map.copyOf`로 방어적 복사됨
- [ ] `aiworks/working/task_m100_66_stage1.md` 작성

---

### Stage 2: ��종 보고서 + todo 갱신

**범위**

- `aiworks/working/task_m100_66_stage2.md` 작성
- `aiworks/report/task_m100_66_report.md` 작성
- `aiworks/todos/todo_20261007.md` 상태 갱신
- `git status` 확인 → 미커밋 0건
- merge/close는 작업지시자 별도 승인 대기

**완료 기준**

- [ ] `aiworks/working/task_m100_66_stage2.md` 작성
- [ ] `aiworks/report/task_m100_66_report.md` 작성
- [ ] `aiworks/todos/todo_20261007.md` 상태 갱신
- [ ] `git status --short` 0건
- [ ] **마지막 커밋 직전** 작업지시자 승인 요청

---

## 3. 단계별 산출물 체크리스트

| 단계 | 산출물 | 위치 | 승인 필요 |
|---|---|---|---|
| 1 | `HttpUrlConnService` 본문 교체 | `now-cm/now-cm-web-http-client/.../HttpUrlConnService.java` | ✅ |
| 1 | `Result` record | `now-cm/now-cm-web-http-client/.../HttpUrlConnService.java` (inner) | ✅ |
| 1 | `ClientRequest` 방어적 복사 | `now-cm/now-cm-web-http-client/.../ClientRequest.java` | ✅ |
| 1 | `DOSSLSocketFactory` 처리 (제거/전환) | `now-cm/now-cm-web-http-client/.../DOSSLSocketFactory.java` | ✅ |
| 1 | `build.gradle` 운영 빌드 분리 | `now-cm/now-cm-web-http-client/build.gradle` | ✅ |
| 1 | 신규 테스트 6건+ | `now-cm/now-cm-web-http-client/src/test/.../HttpUrlConnServiceTest.java`, `ClientRequestTest.java` | ✅ |
| 1 | 단계별 보고서 | `aiworks/working/task_m100_66_stage1.md` | ✅ |
| 2 | 최종 보고서 | `aiworks/report/task_m100_66_report.md` | �� |
| 2 | todo 갱신 | `aiworks/todos/todo_20261007.md` | ✅ |
| **Last** | **마지막 커밋** | `local/task66` | ⚠️ 명시적 승인 필요 |

## 4. 단계별 commit 메시지 규약

```
[Stage 1] task_m100_66 stage1: HttpClient 마���그레이션 + Result record + 방어적 복사
- HttpUrlConnService 내부 구현 java.net.http.HttpClient로 교체
- HttpsURLConnection.setDefault* 호출 0건 (인스턴스별 SSL)
- Result record 전환 + Map.copyOf/List.copyOf 방어적 복사
- ClientRequest Map.copyOf 방어적 복사
- SLF4j logger 통합 (e.printStackTrace 제거)
- DOSSLSocketFactory 처리 (제��� or final 전환)
- disableSslVerification 운영 빌드 분리 (-PallowInsecure)
- 단위 테스트 6건+ (HttpUrlConnServiceTest, ClientRequestTest)
- 영향 컨슈머 2개 모듈 build SUCCESS (now-cm-client, now-cm-crypto-bc)
```

```
[Stage 2] task_m100_66 stage2: 최종 보고서·todo 갱신
```

## 5. 단계별 보고서 템플릿

```markdown
# Stage {N} 완료 보고서 — #66 (task_m100_66)

| 항목 | 값 |
|---|---|
| 단계 | Stage {N} |
| 작업 | (단계 요약) |
| 산출물 | (커밋 해시·파일 목록) |
| 검증 | (gradlew 명령 + 결과) |
| 회귀 | (기존 테스트 0건 실패) |
| 특이사항 | (있으면) |
```

---

**작성일**: 2026-10-07
**작성자**: AI Agent
**상태**: 사용자 승인 (2단계, AC 11개 카테고리, Result record, DOSSLSocketFactory 옵션 A 권장)
