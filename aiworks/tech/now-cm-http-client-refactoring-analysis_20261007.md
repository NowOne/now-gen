# now-cm-web-http-client 리팩토링 분석 보고서

| 항목 | 값 |
|------|-----|
| 작성일 | 2026-10-07 |
| 작성자 | AI Agent (분석만 수행, 소스 미수정) |
| 분석 대상 | `now-cm/now-cm-web-http-client` (소스 3 클래스) |
| 작업 성격 | **분석·제안 단계 (실제 코드 수정 없음)** |

---

## 0. 개요

### 0.1 분석 배경
- 작업지시자 요청에 따라 `now-cm-web-http-client` 모듈의 HTTP 클라이언트(`HttpUrlConnService`, `DOSSLSocketFactory`, `ClientRequest`)를 정적 분석.
- 본 보고서는 **개선 제안 정리**이며, 실제 소스 수정은 포함하지 않는다.
- AGENTS.md 규칙에 따라 실제 리팩토링을 진행하려면 GitHub Issue 등록 → 작업지시자 승인 → 수행 계획서 → 구현 계획서 순서가 필요하다.

### 0.2 분석 기준
1. 코드 악취 및 가독성 (Code Smells & Readability)
2. 성능 및 비효율성 (Performance & Efficiency)
3. Modern Java & Spring Best Practices
4. 예외 처리 및 견고성 (Exception Handling & Reliability)

### 0.3 심각도 분류
- 🚨 **HIGH** : 보안 / 안정성에 직접 영향
- ⚠️ **MED** : 유지보수성 / 확장성에 영향
- 🟢 **LOW** : 코드 정리 수준

---

## 1. 분석 대상 구조

```
now-cm-web-http-client/
├── build.gradle
└── src/main/java/com/nowone/cm/web/http/client/
    ├── HttpUrlConnService.java   (562 lines, HTTP 호출·SSL 설정·Cookie/Header 조립)
    ├── DOSSLSocketFactory.java   (105 lines, Cipher suite 제외 래퍼)
    └── ClientRequest.java        (211 lines, Builder 기반 DTO)
```

`HttpURLConnection` 기반의 레거시 API를 사용하는 단일 서비스 클래스가 562줄로 비대해진 구조다. SSL 컨텍스트 설정, 쿠키·헤더 직렬화, 응답 파싱, Result 변환까지 한 클래스가 담당한다.

---

## 2. 발견 항목 (요약)

| # | 심각도 | 분류 | 항목 | 대상 라인 |
|---|--------|------|------|-----------|
| 1 | 🚨 HIGH | 보안/안정성 | JVM 전역 SSL 컨텍스트 오염 (`setDefault*`) | `HttpUrlConnService.java:167, 218, 220, 245` |
| 2 | 🚨 HIGH | 자원 누수 | `try-with-resources` 미사용 (Input/Output/Reader leak 가능) | `HttpUrlConnService.java:189-197, 399-407, 416-435` |
| 3 | 🚨 HIGH | 동시성 | `DOSSLSocketFactory.enabledCiphers` lazy init + mutable, race 가능 | `DOSSLSocketFactory.java:22, 38-66` |
| 4 | 🚨 HIGH | 견고성 | `e.printStackTrace()` 사용, SLF4j 미활용 | `HttpUrlConnService.java:257, 259` |
| 5 | 🚨 HIGH | 불변성 | `Result` inner class 가변 (`httpStatusCode` public, `changeContent` setter) | `HttpUrlConnService.java:471-561` |
| 6 | 🚨 HIGH | 보안 | Trust-all SSL / HostnameVerifier (운영 빌드 차단 필요) | `HttpUrlConnService.java:230-255` |
| 7 | ⚠️ MED | 설계 | 생성자 폭발 (Telescoping Constructor, 6개) | `HttpUrlConnService.java:50-136` |
| 8 | ⚠️ MED | 불변성 | `ClientRequest` 방어적 복사 누락 | `ClientRequest.java:174-182` |
| 9 | ⚠️ MED | 성능 | `getCookieString` 문자열 연결 비효율 | `HttpUrlConnService.java:298-315` |
| 10 | ⚠️ MED | 설정 | `SSLContext.getDefault()` 사용으로 사용자 프로토콜 무시 | `HttpUrlConnService.java:158-168` |
| 11 | ⚠️ MED | 가독성 | 매직 넘버 검증 (`timeOut > 1000`) | `HttpUrlConnService.java:57, 78, 117` |
| 12 | ⚠️ MED | 일관성 | `Result` null vs 빈 ArrayList 반환 비일관 | `HttpUrlConnService.java:525-552` |
| 13 | ⚠️ MED | 모던 자바 | Anonymous class → Lambda 미전환 | `HttpUrlConnService.java:210-214, 230-239, 248-252` |
| 14 | ⚠️ MED | API 선택 | `HttpURLConnection` 레거�� (HTTP/2, connection pool 미지원) | `HttpUrlConnService.java` 전반 |
| 15 | 🟢 LOW | 가독성 | 주석 오타 ("검사하지 않믕") | `HttpUrlConnService.java:41` |
| 16 | 🟢 LOW | 일관성 | `paramMap.size() > 0` vs `isEmpty()` 혼용 | `HttpUrlConnService.java:345` |
| 17 | 🟢 LOW | 가독성 | 매직 스트링 (`"UTF-8"`, `"TLSv1.2"`, `"X.509"`, `"_DHE_"`, `"_DH_"`) | 다수 |
| 18 | 🟢 LOW | 불변성 | 인스턴스 필드 `final` 미적용 | `HttpUrlConnService.java:35-48` |
| 19 | 🟢 LOW | 문서 | Public 메서드 Javadoc 누락·부실 | 다수 |

---

## 3. 상세 분석

### 3.1 🚨 [HIGH] JVM 전역 SSL 컨텍스트 오염

#### 📍 대상
- `HttpUrlConnService.java:167, 218, 220, 245` — `initExcludedCipherSuites()`, `initSelfSigned()`, `disableSslVerification()`

#### ⚠️ 문제점
```java
// 현재
HttpsURLConnection.setDefaultSSLSocketFactory(dosslSocketFactory);   // JVM 전역
HttpsURLConnection.setDefaultHostnameVerifier(...);                 // JVM 전역
```
- `HttpsURLConnection.setDefault*`는 `static` 메소드로 **JVM 전체**에 적용. 동일 JVM 내 다른 라이브러리·스레드의 모든 HTTPS 호출에 영향을 미친다.
- `HttpUrlConnService` 인스턴스마다 다른 SSL 정책이 필요한 경우, 직전 인스턴스의 설정이 그대로 남아 race 발생.
- 보안 컨텍스트(예: 운영용 truststore)가 "trust-all"로 덮어쓰여지는 보안사고로 직결 가능.
- 멀티테넌트 환경(여러 SSL 정책이 공존해야 하는 MSA)에서는 거의 항상 사고를 유발.

#### ✅ 개선안
```java
// Before: 클래스 내부에서 전역 설정
HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());

// After: 인스턴스 단위 적용 (또는 HttpClient 인스턴스 분리)
protected HttpURLConnection getHttpConnection(URL url, String method) throws IOException {
    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
    if (conn instanceof HttpsURLConnection https && sslContext != null) {
        https.setSSLSocketFactory(sslContext.getSocketFactory());
        if (hostnameVerifier != null) https.setHostnameVerifier(hostnameVerifier);
    }
    // ... 기존 타임아웃/헤더 설정 ...
    return conn;
}
```

#### 🎯 기대 효과
- 인스턴스 격리: 다른 HTTPS 호출과의 정책 충돌 제거
- 테스트/운영 동시 사용 안전: SSL 정책이 독립적으로 유지됨
- 보안 사고 차단: trust-all로 인한 MITM 취약 제거

---

### 3.2 🚨 [HIGH] `try-with-resources` 미사용 → 자원 누수

#### 📍 대상
- `HttpUrlConnService.java:189-197` (`initSelfSigned` InputStream)
- `HttpUrlConnService.java:399-407` (`callHttp` OutputStream)
- `HttpUrlConnService.java:416-435` (`callHttp` InputStream/Reader)

#### ⚠️ 문제점
```java
// 현재 - finally에서 null 체크 후 close
try {
    out = conn.getOutputStream();
    out.write(content.getBytes(encoding));
    out.flush();
} finally {
    if (out != null) out.close();   // flush 누락 가능, close 예외 시 원본 예외 가려짐
}
```
- Java 7+의 `try-with-resources`를 사용하지 않아 close 누락·중복 close 위험.
- `BufferedReader.readLine()`이 `IOException`으로 중단되어도 `close()`가 보장되지 않음 → **커넥션 leak**.
- `getErrorStream()` 분기(line 419-423)에서 에러 스트림 close 누락.
- `initSelfSigned`의 `certIn`은 close가 보장되지만, `BufferedInputStream`과 `FileInputStream`이 wrapping 구조로 한 줄에 묶이지 않아 가독성 저하.

#### ✅ 개선안
```java
// After
try (OutputStream out = conn.getOutputStream()) {
    out.write(content.getBytes(encoding));
    out.flush();
}

try (BufferedReader in = new BufferedReader(
        new InputStreamReader(
            statusCode == 200 ? conn.getInputStream() : conn.getErrorStream(),
            encoding))) {
    StringBuilder sb = new StringBuilder();
    String line;
    while ((line = in.readLine()) != null) sb.append(line);
    return new Result(statusCode, sb.toString(), resHeaderMap, setCookies);
}
```

#### 🎯 기대 효과
- 자원 누수 방지: 어떤 예외에서도 close 보장
- 코드 50% 단축: try/finally 보일러플레이트 제거
- 가독성 향상: 핵심 로직만 남음

---

### 3.3 🚨 [HIGH] `DOSSLSocketFactory.enabledCiphers` thread-safety 결함

#### 📍 대상
- `DOSSLSocketFactory.java:22, 38-66`

#### ⚠️ 문제점
```java
// 현재 - lazy init + mutable field, 동기화 없음
private String[] enabledCiphers = null;

private Socket getSocketWithEnabledCiphers(Socket socket) {
    if (enabledCiphers == null) {
        // ... enabledCiphers 계산 및 할당 (race condition)
    }
    // ...
}
```
- 멀티 스레드 환경(HTTP 클라이언트가 동시 요청 처리)에서 `enabledCiphers`가 두 번 계산되거나 부분 초기화된 배열 참조 가능.
- `String[]`은 참조 자체는 불변이나, `private String[]` 필드가 mutable이고 DCL(Double-Checked Locking) 없이는 안전하지 않음.
- `getSupportedCipherSuites()`(line 80)에서도 `enabledCiphers`를 lazy 검사하므로 동일 race 발생.

#### ✅ 개선안
```java
// After - final + eager init in constructor
public final class DOSSLSocketFactory extends SSLSocketFactory {
    private static final String[] DEFAULT_EXCLUDED = {"_DHE_", "_DH_"};
    private final SSLSocketFactory delegate;
    private final String[] enabledCiphers;

    public DOSSLSocketFactory(SSLSocketFactory sf) {
        this(sf, DEFAULT_EXCLUDED);
    }

    public DOSSLSocketFactory(SSLSocketFactory sf, String[] excludedCipherSuites) {
        super();
        this.delegate = sf;
        this.enabledCiphers = filterCiphers(sf.getSupportedCipherSuites(),
                excludedCipherSuites != null ? excludedCipherSuites : DEFAULT_EXCLUDED);
    }

    private static String[] filterCiphers(String[] source, String[] excluded) {
        List<String> result = new ArrayList<>(source.length);
        for (String c : source) {
            boolean skip = false;
            for (String ex : excluded) if (c.contains(ex)) { skip = true; break; }
            if (!skip) result.add(c);
        }
        return result.toArray(new String[0]);
    }

    private Socket configure(Socket s) {
        if (s instanceof SSLSocket ssl) ssl.setEnabledCipherSuites(enabledCiphers);
        return s;
    }
    // createSocket* 메서드에서 configure() 호출
}
```

#### 🎯 기대 효과
- thread-safe: 생성자에서 1회 초기화, 이후 변경 없음
- NPE 위험 제거: lazy init ��기 제거
- Java 17 패턴 매칭(`instanceof SSLSocket ssl`) 활용

---

### 3.4 🚨 [HIGH] `e.printStackTrace()` 사용

#### 📍 대상
- `HttpUrlConnService.java:257, 259` — `disableSslVerification()`

#### ⚠️ 문제점
```java
// 현재
} catch (NoSuchAlgorithmException e) {
    e.printStackTrace();   // stderr 출력 - 로그 시스템 통합 불가
} catch (KeyManagementException e) {
    e.printStackTrace();
}
```
- `build.gradle`에 `slf4j-api` 의존성이 명시되어 있으나 활용 안 함.
- `printStackTrace()`는 stderr로 가서 운영 로그 수집 시스템에서 누락.
- 예외를 **삼킴(swallow)** — 호출자는 SSL 설정 실패 여��를 알 수 없음.

#### ✅ 개선안
```java
// After
private static final Logger log = LoggerFactory.getLogger(HttpUrlConnService.class);

private void disableSslVerification() {
    try {
        // ... 기존 trustAllCerts 설정 ...
    } catch (NoSuchAlgorithmException | KeyManagementException e) {
        log.error("Failed to disable SSL verification. HTTPS calls may fail.", e);
        throw new IllegalStateException("SSL bypass initialization failed", e);
    }
}
```

#### 🎯 기대 효과
- 로그 통합: 운영 가시성 확보
- 실패 전파: 호출자에게 SSL 설정 실패가 전달됨
- 디버깅 효율성 향상

---

### 3.5 🚨 [HIGH] `Result` inner class의 가변성

#### 📍 대상
- `HttpUrlConnService.java:471-561`

#### ⚠️ 문제점
```java
// 현재
public static class Result {
    int httpStatusCode = 200;      // public field, not final
    public void setData(Object data) { this.data = data; }
    public void changeContent(String content) { this.content = content; }
    // ...
}
```
- `httpStatusCode`가 public + not final.
- `setData`, `changeContent` setter로 결과 객체의 불변성 깨짐.
- HTTP 응답은 본질적으로 immutable한데 가변 객체로 전달 → 동시성 버그, 디버깅 어려움.

#### ✅ 개선안
```java
// After - Java 16+ record
public record Result(
        int httpStatusCode,
        String content,
        Map<String, List<String>> headerMap,
        List<String> cookies,
        Object data
) {
    public Result(int httpStatusCode, String content,
                  Map<String, List<String>> headerMap, List<String> cookies) {
        this(httpStatusCode, content,
             headerMap == null ? Map.of() : Map.copyOf(headerMap),
             cookies == null ? List.of() : List.copyOf(cookies),
             null);
    }

    public String getFirstHeader(String name) {
        return headerMap.getOrDefault(name, List.of())
                        .stream().findFirst().orElse(null);
    }
    public List<String> getHeaders(String name) {
        return headerMap.getOrDefault(name, List.of());
    }
}
```

#### 🎯 기대 효과
- 진정한 불변성: `record`는 final 필드만 허용
- defensive copy: `Map.copyOf` / `List.copyOf`로 외부 변조 차단
- null safety: null 입력 → 빈 컬렉션

---

### 3.6 🚨 [HIGH] Trust-all SSL/HostnameVerifier (보안)

#### 📍 대상
- `HttpUrlConnService.java:230-255` — `disableSslVerification()`

#### ⚠️ 문제점
```java
// 현재
TrustManager[] trustAllCerts = new TrustManager[] {
    new X509TrustManager() {
        public X509Certificate[] getAcceptedIssuers() { return null; }
        public void checkClientTrusted(X509Certificate[] certs, String authType) {}     // 빈 catch
        public void checkServerTrusted(X509Certificate[] certs, String authType) {}     // 빈 catch
    }
};
HostnameVerifier allHostsValid = (hostname, session) -> true;   // 모든 호스트 신뢰
```
- 빈 `checkClientTrusted`/`checkServerTrusted`는 정적 분석 도구가 "예외 삼킴"으로 탐지.
- 중간자 공격(MITM)에 무방비.
- 테스트 목적이지만 **상용 빌드에 포함될 위험**.

#### ✅ 개선안
```java
// 패키지/빌드 프로파일 분리
// src/main/java - 운영: 메서드 부재
// src/test/java 또는 src/dev/java - 테스트: 위 코드 위치

// build.gradle - 운영 빌드에서 제외
tasks.named('compileJava') {
    if (!project.hasProperty('allowInsecure')) {
        exclude '**/DisableSsl*.java'
    }
}
```

또는 `@VisibleForTesting` 주석 + 명시적 opt-in 플래그 패턴.

#### 🎯 기대 효과
- 운영 빌드에 trust-all 코드 포함 방지
- 명시�� opt-in (`-PallowInsecure`)

---

### 3.7 ⚠️ [MED] 생성자 폭발 (Telescoping Constructor Anti-pattern)

#### 📍 대상
- `HttpUrlConnService.java:50-136` — 6개 생성자

#### ⚠️ 문제점
- `HttpUrlConnService(int, String, String, String, List<String>, boolean)` 같은 6-인자 생성자가 어떤 조합으로 호출되는지 추적 어려움.
- null 체크와 검증 로직이 각 생성자마다 중복됨.
- 신규 옵션 추가 시 모든 생성자 시그니처 검토 필요.

#### ✅ 개선안
```java
// After - Builder 패턴
public final class HttpUrlConnService {
    private final int timeOut;
    private final String encoding;
    private final String protocol;
    private final String certFilePath;
    private final List<String> hostList;
    private final boolean disableSslVerification;
    private final boolean excludedCipherSuites;

    private HttpUrlConnService(Builder b) {
        this.timeOut = b.timeOut;
        this.encoding = b.encoding;
        // ... null/empty 가드 통합 ...
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private int timeOut = 60_000;
        private String encoding = "UTF-8";
        private String protocol = "TLSv1.2";
        // ...
    }
}
```

#### 🎯 기대 효과
- 호출 가독성: `HttpUrlConnService.builder().timeOut(60_000).encoding("UTF-8").build()`
- 옵션 추가 시 기존 호출 코드 영향 없음
- 검증 로직 단일화

---

### 3.8 ⚠️ [MED] `ClientRequest` 방어적 복사(Defensive Copy) 누락

#### 📍 대상
- `ClientRequest.java:174-182` — `ClientRequest(Builder)` 생성자

#### ⚠️ 문제점
```java
// 현재
private ClientRequest(Builder builder) {
    this.paramMap = builder.paramMap;   // 참조 그대로
    this.headerMap = builder.headerMap; // 빌더가 이후 put해도 같이 변함
    this.cookieMap = builder.cookieMap;
}
```
- Builder를 `build()` 후에도 재사용하거나 외부에서 map을 수정하면 `ClientRequest` 내부 상태 변동.
- Builder가 immutable하다고 오해하는 사용자 함정.

#### ✅ 개선안
```java
// After (Java 10+)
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

#### 🎯 기대 효과
- 진정한 불변성: 외부 변조 방지
- null safety: null 입력 → 빈 immutable map

---

### 3.9 ⚠️ [MED] `getCookieString()` 문자열 연결 비효율

#### 📍 대상
- `HttpUrlConnService.java:298-315`

#### ⚠️ 문제점
```java
// 현재 - String + 연산 사용
sb.append(entry.getKey() + "=" + entry.getValue().trim());  // 중간 String 객체 생성
```

#### ✅ 개선안
```java
// After
sb.append(entry.getKey()).append('=').append(entry.getValue().trim());
// 또는 Stream + Collectors.joining
return cookieMap.entrySet().stream()
        .map(e -> e.getKey() + "=" + e.getValue().trim())
        .collect(Collectors.joining("; "));
```

#### 🎯 기대 효과
- 매 요청마다 의미 있는 할당 절감
- 가독��� 향상

---

### 3.10 ⚠️ [MED] SSL 프로토콜 설정 누락

#### 📍 대상
- `HttpUrlConnService.java:158-168` — `initExcludedCipherSuites()`

#### ⚠️ 문제점
```java
// 현재
SSLContext sc = SSLContext.getDefault();   // ← JVM 기본 컨텍스트를 사용, 프로토콜 변경 안됨
SSLSocketFactory dosslSocketFactory = new DOSSLSocketFactory(sc.getSocketFactory());
```
- `getDefault()`는 `java.security` 파일 기반 컨텍스트. `getProtocol()` 사용자 입력이 무시됨.
- 사용자가 `TLSv1.3`을 지정해도 실제 적용 안 됨.

#### ✅ 개선안
```java
// After
SSLContext sc = SSLContext.getInstance(protocol);
sc.init(null, null, null);   // 기본 trust manager 사용
```

#### 🎯 기대 효과
- 사용자 지정 TLS 프로토콜이 실제로 적용됨
- 정책 준수 검증 가능

---

### 3.11 ⚠️ [MED] 매직 넘버 / 검증 임계값 불명확

#### 📍 대상
- `HttpUrlConnService.java:57, 78, 117` — `if (timeOut > 1000)`

#### ⚠️ 문제점
- 1000ms 미만은 silent ignore. 의도 불명확.
- 디버깅 시 "왜 설정한 timeout이 적용 안 되지?" 같은 혼란 유발.

#### ✅ 개선안
```java
private static final int MIN_TIMEOUT_MS = 1_000;

public static Builder builder() {
    return new Builder().timeOut(60_000);
}

public Builder timeOut(int ms) {
    if (ms < MIN_TIMEOUT_MS) {
        throw new IllegalArgumentException("timeOut must be >= " + MIN_TIMEOUT_MS + "ms");
    }
    this.timeOut = ms;
    return this;
}
```

#### 🎯 기대 효과
- 명시적 검증: Fail-Fast
- 의도 명시: 상수화된 임계값

---

### 3.12 ⚠️ [MED] `Result.getHeaders()` 반환값 null vs new ArrayList 비일관

#### 📍 대상
- `HttpUrlConnService.java:525-552`

#### ⚠️ 문제점
- `getFirstHeader`는 null 반환, `getHeaders`는 빈 ArrayList 반환 — 같은 header 조회인데 반환 타입 일관성 없음.
- NPE 위험.

#### ✅ 개선안
```java
public Optional<String> getFirstHeader(String name) {
    List<String> list = headerMap.get(name);
    return (list == null || list.isEmpty()) ? Optional.empty() : Optional.of(list.get(0));
}

public List<String> getHeaders(String name) {
    return headerMap.getOrDefault(name, List.of());
}
```

#### 🎯 기대 효과
- NPE 방지
- 반환 타입 일관성: Optional / 빈 List

---

### 3.13 ⚠️ [MED] Anonymous Class → Lambda 변환 가능

#### 📍 대상
- `HttpUrlConnService.java:210-214, 230-239, 248-252`

#### ⚠️ 문제점
- 단일 메서드 anonymous class가 3곳. Java 8+ lambda 미사용.

#### ✅ 개선안
```java
HttpsURLConnection.setDefaultHostnameVerifier((hostname, session) ->
    hostList.contains(hostname));
```

#### 🎯 기대 효과
- 가독성, 코드 라인 절감

---

### 3.14 ⚠️ [MED] Java 11+ `java.net.http.HttpClient` 도입 검토

#### 📍 대상
- 전체 `HttpUrlConnService.java`

#### ⚠️ 문제점
- `HttpURLConnection`은 JDK 1.1 시대 레거시 API.
- connection pool, HTTP/2, WebSocket 미지원.
- `setDefault*` 글로벌 설정 부재 → §3.1 문제의 근본 원인.
- `try-with-resources` 없이는 자원 누수 위험 → §3.2 문제의 근본 원인.

#### ✅ 개선안 (마이그레이션)
```java
// 신규 모듈이라면 아래로 마이그레이션 권장
HttpClient client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(60))
        .sslContext(sslContext)               // 인스턴스별 설정 (전역 오염 없음)
        .sslParameters(sslParams)
        .build();

HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(urlStr))
        .timeout(Duration.ofMillis(timeOut))
        .headers(headersMap)
        .method(method, BodyPublishers.ofString(content))
        .build();

HttpResponse<String> response = client.send(request, BodyHandlers.ofString());
```

#### 🎯 기대 효과
- HTTP/2, connection pool ���원
- 인스턴스별 SSL: §3.1, §3.6 문제 동시 해결
- 코드 60% 감소
- 동기/비동기 API 통일 (`send` vs `sendAsync`)

---

### 3.15 🟢 [LOW] 주석 오타

#### 📍 대상
- `HttpUrlConnService.java:41` — `// ssl 검사 하지 않믕(테스트 용도로 사용)`

#### ✅ 개선안
- `// ssl 검사 하지 않음 (테스트 용도로 사용)`

#### 🎯 기대 효과
- 주석 정확성

---

### 3.16 🟢 [LOW] null/empty 체크 비일관

#### 📍 대상
- `HttpUrlConnService.java:345` — `paramMap.size() > 0` (vs 다른 곳은 `isEmpty()`)

#### ✅ 개선안
- `!paramMap.isEmpty()` 통일. 또는 Stream 기반으로 통합.

---

### 3.17 🟢 [LOW] 상수 추출 필요

#### 📍 대상
- 다수: `"UTF-8"` (line 35), `"TLSv1.2"` (line 45), `"X.509"` (line 185), `"Content-Type"`, `"Cookie"`, `"Set-Cookie"`, `"_DHE_"`, `"_DH_"` (DOSSLSocketFactory)

#### ✅ 개선안
```java
private static final String DEFAULT_ENCODING = "UTF-8";
private static final String DEFAULT_TLS_PROTOCOL = "TLSv1.2";
private static final String CERT_TYPE = "X.509";
private static final Charset CHARSET = StandardCharsets.UTF_8;
private static final String HEADER_CONTENT_TYPE = "Content-Type";
private static final String HEADER_COOKIE = "Cookie";
private static final String HEADER_SET_COOKIE = "Set-Cookie";
```

---

### 3.18 🟢 [LOW] 필드 `final` 미적용

#### 📍 대상
- `HttpUrlConnService.java:35-48`

#### ✅ 개선안
- `HttpUrlConnService`가 생성 후 변경되지 않는다면 모든 인스턴스 필드를 `final`로 선언.

---

### 3.19 🟢 [LOW] JavaDoc 미비

#### 📍 대상
- 다수 public 메서드

#### ✅ 개선안
- `@param`, `@return`, `@throws` 명시.
- 클래스 책임·thread-safety 정책·불변성 명세 추가.

---

## 4. 우선순위 권장 작업 순서

작업지시자 승인을 받아 실제 리팩토링을 진행한다면 다음 순서를 권장한다.

| 단계 | 대상 | 개선 항목 | 비고 |
|------|------|-----------|------|
| 1 | §3.14 HttpClient 마이그레이션 | M-8 (핵심) | §3.1, §3.2, §3.6 동시 해결. 가장 임팩트 큼. |
| 2 | §3.5 Result record | H-5 | §3.12 동시 해결 |
| 3 | §3.7 Builder 패턴 | M-1 | §3.11 매직넘버와 동시 |
| 4 | §3.3 DOSSLSocketFactory final | H-3 | §1.14와 통합 검토 |
| 5 | §3.4 SLF4j logger | H-4 | §3.6 trust-all과 동시 |
| 6 | §3.8 ClientRequest 방어적 복사 | M-2 | |
| 7 | §3.13 Lambda 전환 + §3.17 상수화 + §3.18 final | 코드 정리 | 마지막�� 일괄 적용 |
| 8 | §3.15 ~ §3.19 정리 항목 | 코드 정리 | |

> 위 1단계(§3.14 HttpClient 마���그레이션)는 단독으로도 큰 임팩트가 있으며, 후속 단계의 여러 문제를 동시에 해결한다. 이를 단일 마일스톤(예: m130)의 **첫 번째 이슈**로 진행할 것을 권��한다.

---

## 5. 분석 범위 외 (제안만)

본 분석은 정적 분석이며, 다음은 **별도 트래킹** 권장:

1. **호출처 영향 분석**: `HttpUrlConnService`/`ClientRequest`/`Result`를 사용하는 다른 모듈(예: `now-inter`, `now-share`) 식별 후 시그니처 호환성 검증.
2. **테스트 커��리지**: `src/test/` 디렉토리 부재. 신규 테스트는 HttpClient 마이그레이션과 함께 추가 필요.
3. **JDK 버전 정책**: 프로젝트가 JDK 25를 사용하므로 `java.net.http.HttpClient`의 모든 기능(특히 HTTP/3) 사용 가능.
4. **connection pool 정책**: HttpClient는 기본적으로 connection pool을 가지지만, 도메인별로 별도 pool이 필요한지 검토 필요.

---

## 6. 관련 문서
- `docs/manual/architecture.md` : 전체 아키텍처
- `aiworks/agents/issue-tracker.md` : 이슈 관리 절차
- `AGENTS.md` : ���로젝트 코딩 규칙 및 워크플로우
- `now-cm/AGENTS.md` : now-cm 공통 라이브러리 정책
- `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` : 동일 패턴 분석 사례
- `aiworks/tech/now-cm-security-cert-bc-refactoring-analysis_20261007.md` : 동일 패턴 분석 사례

---

## 7. 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|------|------|--------|-----------|
| 1.0 | 2026-10-07 | AI Agent | 초안 작성 |
