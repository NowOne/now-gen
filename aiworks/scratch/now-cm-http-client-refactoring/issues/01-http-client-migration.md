# [COMMON] now-cm-web-http-client → java.net.http.HttpClient 마이그레이션 (H-1 + H-2 + H-5 + M-8)

Status: needs-triage

## Parent

`aiworks/scratch/now-cm-http-client-refactoring/PRD.md`

## What to build

`now-cm/now-cm-web-http-client` 모듈의 HTTP 클라이언트를 JDK 1.1 레거시인 `java.net.HttpURLConnection`에서 **JDK 11+ 표준 `java.net.http.HttpClient`**로 마이그레이션한다. 이를 통해 다음 네 가지 HIGH 결함을 동시에 해결한다.

1. **H-1** JVM 전역 SSL 컨텍스트 오염 제거 → 인스턴스별 SSL 정책 보장
2. **H-2** `try-with-resources` 패턴으로 자원 누수 차단
3. **H-5** `Result` inner class를 `record`로 변환하여 진정한 불변성 확보
4. **M-8** HTTP/2 + connection pool 지원으로 성능 향상 + 레거시 API 의존 제거

## 변경 대상

| 파일 | 변경 내용 |
|------|----------|
| `HttpUrlConnService.java` | 내부 구현을 `HttpClient`로 전면 교체. public API(`call(ClientRequest) → Result`)는 **시그니처 호환 유지**(breaking change 회피). |
| `HttpUrlConnService.Result` (inner) | `record`로 변환. `headerMap`/`cookies`는 `Map.copyOf`/`List.copyOf`로 방어적 복사. |
| `ClientRequest.java` | 방어적 복사 적용(§3.8, H-5 보완). |
| `DOSSLSocketFactory.java` | 마이그레이션 후 의존성 제거 또는 thread-safe 전환(§3.3, H-3 해결). 운영에서 cipher suite 제외가 필요한지 결정 후 처리. |
| `build.gradle` | (선택) dev profile에서 `disableSslVerification` 제외 처리(§3.6, H-6 해결). |

### HttpClient 도입 핵심 패턴

```java
// HttpClient 인스턴스 — 필드로 보관, 외부에서 close() 관리
private final HttpClient httpClient;

// SSL 인스턴스 설정 (전역이 아닌 인스턴스)
this.httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(timeOut))
        .sslContext(sslContext)                     // 인스턴스별 SSL
        .sslParameters(sslParams)
        .version(HttpClient.Version.HTTP_2)        // HTTP/2 우선
        .build();

// 요청
HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(urlStr))
        .timeout(Duration.ofMillis(timeOut))
        .headers(headersMap)                        // Map<String, String> → headers()
        .method(method, HttpRequest.BodyPublishers.ofString(content, charset))
        .build();

// 응답 — try-with-resources는 HttpResponse에 불필요, BodyHandlers가 자원 관리
HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(encoding));
return new Result(response.statusCode(), response.body(), response.headers().map(), cookies);
```

### SSL 설정 (H-1 해결)

- `HttpsURLConnection.setDefault*` 호출 0건으로 전환
- `HttpClient` 빌더에 인스턴스별 `sslContext` / `sslParameters` 주입
- `disableSslVerification`는 dev profile에서만 활성화 (예: `if (devProfile)`)

### Result record (H-5 해결)

```java
public record Result(
        int httpStatusCode,
        String content,
        Map<String, List<String>> headerMap,
        List<String> cookies,
        Object data
) {
    // 방어적 복사 compact constructor
    public Result {
        headerMap = headerMap == null ? Map.of() : Map.copyOf(headerMap);
        cookies   = cookies   == null ? List.of() : List.copyOf(cookies);
    }
    // 기존 호환용 추가 생성자
    public Result(int code, String content, Map<String, List<String>> h, List<String> c) {
        this(code, content, h, c, null);
    }
}
```

## Acceptance criteria

### 마이그레이션 검증
- [ ] `HttpUrlConnService`가 내부적으로 `java.net.http.HttpClient` 사용
- [ ] `HttpURLConnection`/`HttpsURLConnection` 직접 사용 0건 (grep으로 확인)
- [ ] `HttpsURLConnection.setDefault*` 호출 0건
- [ ] 외부 동작(시그니처): `call(ClientRequest)` 반환 타입 `Result`는 호환 유지

### 보안/안정성 (H-1, H-2, H-6)
- [ ] 동일 JVM 내 두 개의 `HttpUrlConnService` 인스턴스가 서로 다른 SSL 정책을 가질 수 있음 (수동 테스트)
- [ ] 모든 I/O 자원이 try-with-resources 또는 `BodyHandlers`로 관리됨
- [ ] `disableSslVerification`이 운영 빌드에서 명시적으로 분리됨 (Gradle task exclude 또는 `@RequiresOptIn`)

### 불변성 (H-5)
- [ ] `Result`가 `record`로 선언됨
- [ ] `Result.headerMap`, `Result.cookies`가 `Map.copyOf`/`List.copyOf`로 방어적 복사됨
- [ ] 기존 `Result` 사용처(`getFirstHeader`, `getLastHeader`, `getHeaders`, `getHttpStatusCode`, `getContent`, `getData`, `setData`, `changeContent`)가 모두 호환됨
  - [ ] `setData`/`changeContent`는 제거 또는 deprecate 표시

### Thread-safety (H-3)
- [ ] `DOSSLSocketFactory`가 마이그레이션 후 제거되거나, `final` + eager init + thread-safe로 전환됨
- [ ] `DOSSLSocketFactory` 제거 시, 의존성 (`Cipher Suite 제외`)이 필요한지 확인 후 결정

### 성능 (M-8)
- [ ] HTTP/2 우선 협상 (`HttpClient.Version.HTTP_2` 기본값)
- [ ] Connection pool 기본 활성화 (HttpClient 기본 동작)

### 테스트
- [ ] 단위 테스트 추가: 
  - 정상 GET/POST/PUT 호출 → 200/4xx/5xx 응답 처리
  - SSL 검증 (인스턴스별 SSL 정책 격리)
  - `try-with-resources` 자원 해제 (mock으로 close 검증)
  - `Result` record 불변성 검증 (방어적 복사)
  - `ClientRequest` 방어적 복사 검증
- [ ] 영향 컨슈머(`now-inter`, `now-share`, `now-login`) 빌드 SUCCESS

## 의존성

- JDK 25 환경 (이미 `java.net.http.HttpClient` 사용 가능)
- 기존 호출처의 public API 사용 패턴 보존
- `DOSSLSocketFactory` 제거 결정 시: `Cipher Suite 제외` 요구사항이 다른 모듈에 있는지 확인 필요

## Blocked by

- None (단독 진행 가능)

## Blocked (후속 작업)

- 매직 스트링 상수화 (`"UTF-8"`, `"TLSv1.2"`, `"X.509"` 등) — 본 PR 범위 외, 후속 이슈
- `disableSslVerification` 빌드 분리 정책 — 빌드 시스템 정책 결정 필요
- 비동기 API(`sendAsync`) 도입 — 별도 검토
- `now-inter`/`now-share` 등 컨슈머의 HTTP 호출 패턴 자체 개선 — 본 라이브러리 안정화 후 별도 트랙

## 참고

- 분석 보고서: `aiworks/tech/now-cm-http-client-refactoring-analysis_20261007.md` §3.1, §3.2, §3.5, §3.6, §3.14
- Java 11 HttpClient 공식 문서: https://docs.oracle.com/en/java/javase/11/docs/api/java.net.http/java/net/http/HttpClient.html
- 동일 패턴 분석 사례: `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md`, `aiworks/tech/now-cm-security-cert-bc-refactoring-analysis_20261007.md`
- 진행 절차: AGENTS.md §"타스크 번호 관리"에 따라 이슈 → 브랜치 → 계획서(`aiworks/plans/task_m{숫자}_{이슈번호}.md`) → 구현 계획서 → 단계별 보고서 순서

## 추정 작업 단계

| 단계 | 내용 | 완료 기준 |
|------|------|----------|
| 1 | (a) `HttpClient` 필드 + 빌더 도입. (b) `callHttp`/`call` 본문 교체. (c) SSL 컨텍스트 인스턴스화. (d) `Result` record 전환 + 방어적 복사. (e) `ClientRequest` 방어적 복사. (f) `DOSSLSocketFactory` 처리 결정. (g) `disableSslVerification` 빌드 분리. (h) 단위 테스트 5+건. (i) 영향 컨슈머 빌드 검증. | AC 전부 충족, 영향 모듈 SUCCESS |
| 2 | 최종 보고서 + todo 갱신 | `task_m{숫자}_report.md`, todo 갱신, `git status` 미커밋 0건 |

## Comments

<!-- 작업지시자 피드백 / 진행 이력 -->
