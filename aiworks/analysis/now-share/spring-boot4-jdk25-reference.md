# Spring Boot 4.0 + JDK 25 리팩토링 참고 가이드

> 본 문서는 `now-share` 리팩토링 작업 시 참고할 Spring Boot 4.0 / Spring Framework 7.0 / JDK 25 LTS의 신기능·Deprecated 항목·코드 리뷰 grep 패턴을 정리한 참고 문서이다.
>
> 작성 근거: `lib-1` (Spring Boot 4.0 + JDK 25 모범 사례 조사) + `exp-1`/`exp-2` 결과.

---

## 1. 환경 전제

| 항목 | 버전 | 비고 |
|------|------|------|
| Spring Boot | 4.0 GA (2025-11-20) → 4.1.x | Spring Framework 7.0 기반 |
| JDK | 25 LTS (2025-09-16 GA) | Virtual Threads, Scoped Values 정식 |
| Jakarta EE | 11+ (`jakarta.*`) | `javax.*` 제거됨 |
| JPA | JPA 3.2 / Hibernate ORM 7.1·7.2 | `@EntityGraph`/fetch join/`@BatchSize`로 N+1 제거 |
| Jackson | Jackson 3 (`tools.jackson.*`) | Jackson 2는 `spring-boot-jackson2` stop-gap module (deprecated) |

---

## 2. 권장 패턴 (Best Practices)

### 2.1 HTTP 클라이언트

| 용도 | 권장 | 비권장 | 출처 |
|------|------|--------|------|
| 명령형/블로킹 | **`RestClient`** | `RestTemplate` (deprecated, 8.0에서 제거 예정) | [state-of-http-clients](https://spring.io/blog/2025/09/30/the-state-of-http-clients-in-spring) |
| 리액티브/스트리밍 | **`WebClient`** (유지) | - | 동일 |

### 2.2 REST 에러 응답

- **`ProblemDetail` (RFC 7807/9457)** + `ResponseEntityExceptionHandler`
- `@RestControllerAdvice`로 통일

### 2.3 JPA / 영속성

- OSIV (Open Session In View) **끄기**: `spring.jpa.open-in-view=false` 권장
- N+1 해결: `@EntityGraph(attributePaths=...)` 또는 fetch join
- 대량 컬렉션은 `@BatchSize`
- 트랜잭션 경계 명확화 (Service 레이어)

### 2.4 Null Safety

- **JSpecify** (`org.jspecify.annotations.Nullable`) 사용
- 기존 Spring `org.springframework.lang`는 **deprecated** → 마이그레이션 권장
- 출처: [null-safe Boot 4](https://spring.io/blog/2025/11/12/null-safe-applications-with-spring-boot-4)

```java
// build.gradle
dependencies {
    implementation("org.jspecify:jspecify:1.0.0")
}

// package-info.java
// ⚠️ 하위 패키지에 자동 적용되지 않음. DTO·부분 수정의 nullable 필드를 먼저 기술.
// IDE 또는 정적 분석 도구·CI 판정 기준까지 명시 권장.
@NullMarked
package com.nowone.share.cmm.dto;

// 공개 API
public @Nullable ShareConfig.DTO findConfig(String configId);
public ShareConfig.DTO getRequiredConfig(String configId);  // non-null by default
```

### 2.5 DI (의존성 주입)

- **생성자 주입 + `final`** 권장
- 필드 주입(`@Autowired` field)은 **비권장** (테스트성·불변성 저해)

### 2.6 동시성 / Virtual Threads

| 기능 | 상태 | 사용 시 주의 |
|------|------|---------------|
| Virtual Threads | JDK 21 정식, Spring Boot 3.2+ | `spring.threads.virtual.enabled=true` |
| Scoped Values | **JDK 25 정식** (JEP 506) | `ThreadLocal` 대체 검토 |
| Structured Concurrency | **JDK 25 5차 Preview** (JEP 505) | `--enable-preview` 필요, **JEP 525 (JDK 26)에서 6차 Preview 예정** (Spring 버전이 아닌 JDK 버전 기준) |
| Stream Gatherers | Java 24 정식 (JEP 485) | `windowFixed`/`windowSliding`/`scan`/`fold`/`mapConcurrent` |

> **주의**: WebClient는 deprecated가 아님 (리액티브 스택의 정식 클라이언트, 7.0에서도 유지).

### 2.7 리질리언스 (Resilience)

- Spring Framework 코어 `org.springframework.core.retry` + `@Retryable`
- `@ConcurrencyLimit`, `@EnableResilientMethods`
- ⚠️ **Spring Retry 라이브러리의 보편적 "제공하는 기능"은 아님** — Spring Framework 코어에 resilience 기능이 추가된 것이며, 저장소가 Spring Retry를 의존성으로 사용 중인지 확인 필요

### 2.8 설정 / 스타터

| Boot 3.x | Boot 4.0 |
|----------|----------|
| `spring-boot-starter-web` | `spring-boot-starter-webmvc` |
| `spring-boot-starter-security-oauth2-client` | `spring-boot-starter-security-oauth2-client` (유지) |
| - | `spring-boot-starter-validation` (세분화) |
| - | `spring-boot-starter-restclient` |

---

## 3. Deprecated / 마이그레이션 필요 항목

### 3.1 Spring Boot 4.0에서 제거·비권장

| 항목 | 상태 | 대체 |
|------|------|------|
| `javax.annotation` / `javax.inject` | **제거** | `jakarta.annotation` / `jakarta.inject` |
| `spring-jcl` (Apache Commons Logging) | 제거 | 1.3.0 |
| `ListenableFuture` | **제거** | `CompletableFuture` |
| OkHttp3, WebJars `webjars-locator-core`, `Theme`, Undertow | 제거 | - |
| `HttpHeaders`의 `MultiValueMap` 상속 | 제거 (더 이상 상속 X) | `asMultiValueMap()`은 deprecated |
| Jackson 2 | **deprecated** | Jackson 3 (`tools.jackson.*`) |
| `@JsonComponent` | deprecated | `@JacksonComponent` |
| `Jackson2ObjectMapperBuilderCustomizer` | deprecated | `JsonMapperBuilderCustomizer` |
| `RestTemplate` | **7.0에서 deprecated, 7.1(2026-11)에서 `@Deprecated`, 8.0에서 제거** | `RestClient` |
| Springfox, Swagger 2.x | deprecated | springdoc-openapi |
| JUnit 4 | **deprecated** | JUnit 6 + `SpringExtension` |
| `PathMatcher` / `AntPathMatcher` | deprecated | `PathPattern` |
| `spring-security-access`의 `AccessDecisionManager` / `AccessDecisionVoter` | legacy 모듈로 이동 | Authorization API (`AuthorizationManager`) |
| `org.springframework.lang.Nullable` / `NonNull` | deprecated | `org.jspecify.annotations.Nullable` |
| OSIV 기본값 | `open-in-view=true` 유지 (anti-pattern) | `spring.jpa.open-in-view=false` 권장 |

### 3.2 마이그레이션 영향 (now-share)

| 영향 | 파일/영역 | 상태 |
|------|-----------|------|
| `javax.*` 사용 | now-share 전역 | ✅ 0건 (이미 `jakarta.*`로 마이그레이션됨) |
| `RestTemplate` 사용 | - | ✅ 0건 (RestClient 기반) |
| `org.springframework.lang.Nullable` | - | ✅ 0건 (전혀 사용 안 함) |
| `ListenableFuture` | - | ✅ 0건 |
| Jackson 2 (`com.fasterxml.jackson`) | now-share 전역 | ⚠️ 확인 필요 (`grep -n "com\.fasterxml\.jackson"`) |
| `WebJars`, `OkHttp3`, `Undertow` | - | ✅ 0건 |
| Springfox / Swagger 2 | - | ✅ 0건 |
| JUnit 4 | - | ✅ 0건 (확인됨) |

> **Jackson 2 / 3 점검 권장**: `com.fasterxml.jackson` 패키지 import가 남아 있는지 확인 후 마이그레이션.

---

## 4. JDK 25 신기능 활용 가이드

### 4.1 Records (Java 16 정식)

DTO 10종 boilerplate의 **제한적 대체** 후보. 단, 기존 `architecture.md:195-208`의 "표준 nested class 구조"와 호환되지 않으므로 **직접 통합은 보수적**, 코드 생성기(annotation processor) 검토가 현실적.

### 4.2 Sealed Classes (Java 17 정식)

DTO의 `Event/Id/DTO/Input/Request/RequestInput/Response/ResponseInput` 8개 nested class에 sealed 적용 검토. 단, **소비 도메인 호환성 검증 필수**.

### 4.3 Pattern Matching / Switch Expression (Java 21 정식)

```java
// QueryDslConfig.java:57-87의 if-else 14단을 switch expression으로
return switch (dbname.toLowerCase()) {
    case "oracle" -> OracleTemplates.builder().build();
    case "mysql", "mariadb" -> MySQLTemplates.builder().build();
    case "postgresql" -> PostgreSQLTemplates.builder().build();
    case "sqlserver" -> SQLServerTemplates.builder().build();
    // ...
    default -> H2Templates.builder().build();
};
```

### 4.4 Virtual Threads (Java 21 정식)

```yaml
# application.yml
spring:
  threads:
    virtual:
      enabled: true
```

- `Thread.sleep(50)` 같은 캐시 backoff도 virtual thread 친화적으로 동작
- `synchronized` 블록은 virtual thread에서 **pinning** 발생 가능했으나, **JEP 491 (JDK 24)** 으로 일반적인 pinning 문제는 ���선됨. **일괄 `ReentrantLock`로 교체하라는 권고는 부적절**

### 4.5 Scoped Values (JDK 25 정식, JEP 506)

- `ThreadLocal` 대체 (불변·단방향)
- **Virtual Threads와 자동 호환** (Structured Concurrency의 child task로 한정; 임의로 생성한 virtual thread에는 자동 상속되지 않음)
- MDC(요청 ID, 보안 컨텍스트) 공유에 활용 검토
- ⚠️ **SLF4J MDC·Spring SecurityContext와는 자동 연���되지 않음** (Spring 7.x에 통합 모듈 존재 여부 확인 필요)

```java
private static final ScopedValue<String> REQUEST_ID = ScopedValue.newInstance();

public void handleRequest(String requestId, Runnable handler) {
    ScopedValue.where(REQUEST_ID, requestId).run(handler);
}

public String currentRequestId() {
    return REQUEST_ID.get();
}
```

### 4.6 Stream Gatherers (Java 24 정식, JEP 485)

```java
// 1000건씩 묶어서 처리
list.stream()
    .gather(Gatherers.windowFixed(1000))
    .forEach(batch -> processBatch(batch));
```

### 4.7 Structured Concurrency (JDK 25 5차 Preview, JEP 505)

```bash
# --enable-preview 필요
java --enable-preview --source 25 ...
```

- `StructuredTaskScope.open(...)`로 I/O 팬아웃 합성
- 취소 전파·구조적 관측성
- Spring Framework 7의 `RestClient` 조합과 정합

---

## 5. 코드 리뷰 grep 패턴

```bash
# 1. javax.* 잔존 (jakarta로 마이그레이션 필요)
rg -n "import javax\.(annotation|inject|persistence|servlet|validation|transaction)"
rg -n "javax\.(annotation|inject)\.[A-Z]"

# 2. RestTemplate 사용 (RestClient 권장)
rg -n "\bRestTemplate\b"
rg -n "new RestTemplate\(|AsyncRestTemplate"

# 3. Spring Security 구식 API
rg -n "WebSecurityConfigurerAdapter|authorizeRequests\(|antMatchers\(|mvcMatchers\(|regexMatchers\(|AccessDecisionManager|AccessDecisionVoter"

# 4. 필드 주입 (생성자 주입 권장)
rg -n -U "@Autowired\s+(private|protected)\s"

# 5. 제거된/비권장 API
rg -n "ListenableFuture|webjars-locator-core|spring-jcl|okhttp3"
rg -n "com\.fasterxml\.jackson"          # Jackson3 = tools.jackson (단, jackson-annotations 예외)
rg -n "springfox|io\.swagger|@Api\("     # Swagger2/Springfox → springdoc-openapi
rg -n "org\.springframework\.lang\.(Nullable|NonNull)"   # → org.jspecify

# 6. JPA/성능 안티패턴
rg -n "spring\.jpa\.open-in-view\s*[:=]\s*true"          # OSIV 유지 의도 확인
rg -n "FetchType\.EAGER|@OneToMany\([^)]*fetch\s*=\s*FetchType\.EAGER"
rg -n "\.findAll\(\)"                                    # N+1/전량조회 의심
rg -n "System\.out\.println|printStackTrace\(\)"          # SLF4J 미사용

# 7. 동시성/가상스레드 점검
rg -n "ThreadLocal<|InheritableThreadLocal"              # ScopedValue 전환 검토
rg -n "new Thread\(|Executors\.newFixedThreadPool|newCachedThreadPool"
rg -n "StructuredTaskScope"                              # preview → --enable-preview 필요 확인
rg -n "spring\.threads\.virtual\.enabled"                # VC 활성 여부

# 8. 컨트롤러/예외 처리
rg -n "@ControllerAdvice"                                # REST 전용이면 @RestControllerAdvice 검토
rg -n "catch\s*\(\s*Exception\s+\w+\s*\)\s*\{\s*\}"      # 예외 삼킴
rg -n "@Transactional" -A3                               # private/self-invocation 프록시 무효 확인
```

> **주의**: 매치 항목은 반드시 컨텍스트(신규/레거시, 리액티브 여부)를 확인 후 판정. `WebClient`, `@ControllerAdvice`, `StructuredTaskScope`는 마이그레이션 대상이 아닌 **의도적 사용**일 수 있다.

---

## 6. now-share 현재 상태 점검 결과

| 점검 항목 | 결과 | 조치 |
|-----------|------|------|
| `javax.*` 사용 | 0건 | ✅ |
| `RestTemplate` | 0건 | ✅ |
| `org.springframework.lang.Nullable` | 0건 | ✅ (JSpecify 적용 권장) |
| `ListenableFuture` | 0건 | ✅ |
| Jackson 2 (`com.fasterxml.jackson`) | ⚠️ 확인 필요 | `jackson-annotations`는 호환, Gson 기반 `JsonUtil` 사용처는 별도 확인 |
| Springfox / Swagger 2 | 0건 | ✅ |
| JUnit 4 | 0건 | ✅ |
| OSIV 기본값 | ⚠️ 확인 필요 | `application.yml` 검토, `spring.jpa.open-in-view=false` 권장 |
| `@Autowired` 필드 주입 (실행) | 1건 (`ShareConfigJPAdapterRepository.java:34`) | F-08 |
| `@Resource` 필드 주입 (실행) | 1건 (`ShareSolidCacheRestRepositoryController.java:33`) | F-08 |
| `// @Autowired` / `// @Resource` 주석 잔재 | 57건 | F-08, 즉시(주석 정리 시) |
| `System.out.println` | 주석 블록 내 1건 | F-12 |
| `Thread.sleep` | 주석 블록 내 | F-11 |
| Virtual Threads 설정 | ⚠️ 확인 필요 | `application.yml` 검토 |
| **Boot 4.1.0 + Hibernate 7.4.1.Final** | resolved dependency | 일반 조합(Boot 4.0 + Hibernate 7.1)과 구분 |

---

## 7. 정오표 (oracle 재검토 반영)

> 원본 lib-1 결과에서 ora-2 검토로 정정된 항목.

| 항목 | 정정 전 표현 | 정정 |
|------|-------------|------|
| `synchronized` | "Virtual Threads 환경에서 `synchronized` → `ReentrantLock` 일괄 교체" | **JEP 491 (JDK 24)** 로 일반적인 pinning 문제 개선. **일괄 교체 권고는 부적절**. 핫 경로에 한해 profile 기반 점진 전환 |
| ScopedValue | "하위 virtual thread에 자동 상속" | **임의 생성 thread에 자동 상속되지 않음**. Structured Concurrency의 child task로 한정. **SLF4J MDC·Spring SecurityContext와 자동 연동되지 않음** |
| Structured Concurrency | "7.1에서 6차 Preview" | Spring 버전이 아닌 **JDK 버전 기준** (JEP 525, JDK 26) |
| switch expression | "Java 21 정식" | Java 14 정식, **pattern matching for switch**는 Java 21 정식 |
| Spring Retry | "제거됨" | Spring Framework 코어 resilience 추가일 뿐, **저장소 의존성 사용 여부 별도 확인** |
| `javax.*` | "전체 제거" | **Jakarta로 이동한 EE 패키지만** 대상. JUnit 4·Springfox는 Boot 4.0 지원 종료이며 프로젝트 자체의 deprecated와 구분 |
| `ProblemDetail` | "일괄 도입" | 현재 `CmmDTO.Response/processError` 표준과 **호환되지 않을 수 있음** — 공통 REST 계약 변경안으로 별도 다룸 |
| `com.fasterxml.jackson` | "전부 Jackson 3로 마이그레이션" | `jackson-annotations`는 호환. Gson 기반 `JsonUtil` 사용처는 별도 확인 |
| `@NullMarked` | "package annotation으로 자동 적용" | 하위 패키지에 자동 적용되지 않음. **DTO·nullable 필드를 먼저 기술**. IDE/정적 분석 도구/CI 판정 기준 명시 권장 |
| record | "DTO nested class와 호환되지 않음" | record는 nested class 선언 가능. **장벽은 `CmmDTO.DTO/Input` 상속 제약**과 공통 GraphQL controller의 상속 사용 |

---

## 8. 출처

- [Spring Boot 4.0 Migration Guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)
- [Spring Boot 4.0 GA](https://spring.io/blog/2025/11/20/spring-boot-4-0-0-available-now)
- [Spring Framework 7.0 Release Notes](https://github.com/spring-projects/spring-framework/wiki/Spring-Framework-7.0-Release-Notes)
- [The state of HTTP clients in Spring](https://spring.io/blog/2025/09/30/the-state-of-http-clients-in-spring)
- [Spring Security 7 migration](https://docs.spring.io/spring-security/reference/7.0/migration/)
- [Null-safe applications with Spring Boot 4](https://spring.io/blog/2025/11/12/null-safe-applications-with-spring-boot-4)
- [Open EntityManager in View (OSIV)](https://docs.spring.io/spring-boot/reference/data/sql.html)
- [JEP 444: Virtual Threads](https://openjdk.org/jeps/444)
- [JEP 485: Stream Gatherers](https://openjdk.org/jeps/485)
- [JEP 505: Structured Concurrency (Preview)](https://openjdk.org/jeps/505)
- [JEP 506: Scoped Values](https://openjdk.org/jeps/506)
- [OpenJDK JDK 25 Project](https://openjdk.org/projects/jdk/25/)

---

> 본 문서는 참고용이며, 리팩토링 작업 시 발견되는 새로운 Deprecated 항목이나 신기능은 본 문서에 갱신한다.
