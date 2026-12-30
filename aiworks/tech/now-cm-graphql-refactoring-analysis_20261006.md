# now-cm-graphql 리팩토링 분석 보고서

| 항목 | 값 |
|------|-----|
| 작성일 | 2026-10-06 |
| 작성자 | AI Agent (분석만 수행, 소스 미수정) |
| 분석 대상 | `now-cm/now-cm-graphql`, `now-cm/now-cm-graphql-controller`, `now-cm/now-cm-graphql-service` + 상속 구현체(`GraphQlDataFetcherExceptionResolver` × 10+ 도메인 서버, `GqlSchemaMappingAspect` 사용처) |
| 분��� 범위 | 소스 11개 클래스 + 테스트 2개 (`AbstractDataFetcherExceptionResolver`, `CmGraphQLException`, `CmGraphQlMsgXssException`, `CmDocumentGraphqlInterceptor`, `GqlSchemaMappingAspect`, `AbstractBaseQueryGqlController`, `AbstractBaseMutationGqlController`, `RootGqlController`, `GqlBatchLoadHelper`, `GqlService`, `AbstractGqlService`, `AbstractSolidCacheGqlService`) |
| 작업 성격 | **분석·제안 단계 (실제 코드 수정 없��)** |
| 관련 버전 | Spring Boot 4.1.1 / spring-graphql 2.0.4 / graphql-java 23.x / JDK 25 / aspectj 1.9.22 / owasp-encoder 1.4.0 |

---

## 0. 개요

### 0.1 분석 배경
- 본 보고서는 작업지시자 요청에 따라 `now-cm-graphql` 프로젝트군(`now-cm-graphql`, `now-cm-graphql-controller`, `now-cm-graphql-service`)의 소스 코드를 정적 분석한 결과이다.
- 본 보고서는 **개선 제안 정리**���며, 실제 소스 수정은 포함하지 않는다.
- AGENTS.md 규칙에 따라 실제 리팩토링을 진행하려면 GitHub Issue 등록 → 작업지시자 승인 → 수행 계획서(`task_m{xx}_{nn}.md`) → 구현 계획서(`task_m{xx}_{nn}_impl.md`) ���서가 필요하다.
- 본 분석은 모든 도메인 서버(10+ 곳)에서 동일하게 상속·사용되는 **공통 라이브러리**이므��, 변경 시 영향 범위가 매우 넓다. 따라서 한 번에 큰 폭의 변경보다는, **High → Medium → Low** ��서로 단계적 적용을 권장한다.

### 0.2 분석 기준
1. **코드 악취 및 가독��� (Code Smells & Readability)**
   - 불필요하게 복잡하거나 거대한 클래스/메서드 (Long Method, Large Class)
   - 중복 코드 및 하드코딩된 상수/문자열
   - 명확하지 않은 변수/메서드 명명 규칙 및 ���석 미비
2. **성능 및 비효율성 (Performance & Efficiency)**
   - N+1 문제, 불필요한 반복문/객체 생성, 비효율적인 DB/JPA 쿼리
   - 스트림(Stream) API, 비동기, Caching 적용 가능 구간
   - 메모리 누수 위험 요소 (Resource leak, Stream/Connection 미반납 등)
3. **Modern Java & Spring Best Practices (최신 표준 준수)**
   - Spring Boot / Spring Data / Security 모듈 내 권장되지 않는 Deprecated 코드 사용 여부
   - 불변성(Immutability) 보장 (final, 생성자 주입 등)
4. **예외 처리 및 견고성 (Exception Handling & Reliability)**
   - Standard/Custom Exception 구분의 모호함, 무분별한 catch (Exception e) 및 로그 누락/중복
   - Null Safety (Optional, `@NonNull`/`@Nullable` 사용 상태)

### 0.3 심각도 분류
- 🔴 **HIGH** : ��안 / 안정성에 직접 영향. 즉시 수정 권장.
- 🟠 **MEDIUM** : 유지보수성 / 확장성에 영향. 다음 리팩토링 사이클에서 처리.
- 🟢 **LOW** : 코드 ���리 수준. 여유 시점 처리.

---

## 1. 분석 대상 구조

### 1.1 모듈 트리

```
now-cm/
├── now-cm-graphql/                       (Core: 예외 + 인터셉터)
│   ├── filter/CmDocumentGraphqlInterceptor.java
│   └── exception/
│       ├── AbstractDataFetcherExceptionResolver.java   (172 lines)
│       ├── CmGraphQLException.java                      (104 lines)
│       └── CmGraphQlMsgXssException.java                (71 lines)
│
├── now-cm-graphql-controller/            (Web: 컨트롤러/AOP/Batch 유틸)
│   ├── AbstractBaseMutationGqlController.java           (51 lines)
│   ├── AbstractBaseQueryGqlController.java              (57 lines)
│   ├── RootGqlController.java                           (30 lines)
│   ├── GqlSchemaMappingAspect.java                      (125 lines)
│   └── GqlBatchLoadHelper.java                          (78 lines)
│
└── now-cm-graphql-service/               (Service: 그래프QL 서비스 어댑터)
    ├── GqlService.java                                  (24 lines, interface)
    └── abst/
        ├── AbstractGqlService.java                      (69 lines)
        └── AbstractSolidCacheGqlService.java            (70 lines)
```

### 1.2 의존 관계
- `now-cm-graphql-controller` → `now-cm-graphql` (api), `now-cm-graphql-service` (api)
- `now-cm-graphql-service` → `now-cm-graphql-controller` 없음 (단방향)
- 모든 도메인 서버(am, flm, hr, corp, ct, login, share, sync, mvc-server 등)는 `GraphQlDataFetcherExceptionResolver`를 통해 `AbstractDataFetcherExceptionResolver`를 상속 사용.

---

## 2. 🔴 High Priority (Critical)

### H-1. `@Bean` 메소드가 호출되지 않는 디자인 결함

| 항목 | 내용 |
|---|---|
| 대상 | `com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolver#exceptionResolver()` (L152-170) |
| 카테고리 | Modern Java & Spring Best Practices, Exception Handling |
| 문제 | 추상 클래스 안에 `@Bean` 메소드를 두었지만, 상위 클래스에 `@Configuration`이 없고, 실제로 모든 컨슈머(`GraphQlDataFetcherExceptionResolver` — 10+ 도메인 서버)는 `@Component`로 등록되어 있어 Spring의 Configuration 파싱 대상에서 제외됩니다. 결과적으로 **이 `@Bean` 메소드는 어디서도 호출되지 않아**, Spring Boot가 자동 등록하는 기본 `ExceptionHandler`만 동작합니다. |
| 영향 | 다국어 메시지·errorId·msgArgs·dataMap이 클라이언트에 전달되지 않음. 로그 포맷도 분산되어 운영 가시성 저하. |

**Before (현 코드)**
```java
public abstract class AbstractDataFetcherExceptionResolver {
    // ...
    @Bean
    DataFetcherExceptionResolver exceptionResolver() {       // ❌ 호출되지 않음
        return DataFetcherExceptionResolver.forSingleError((ex, env) -> {
            if (ex instanceof CmGraphQLException) { ... }
            ...
        });
    }
}
```
```java
// 컨슈머: 모든 도메인 서버
@Component("graphQlDataFetcherExceptionResolver")
public class GraphQlDataFetcherExceptionResolver extends AbstractDataFetcherExceptionResolver {
    protected GraphQlDataFetcherExceptionResolver(MessageSource messageSource) { super(messageSource); }
}
```

**After (개선안) — `DataFetcherExceptionResolverAdapter`를 상속**
```java
@Slf4j
public abstract class AbstractDataFetcherExceptionResolver
        extends DataFetcherExceptionResolverAdapter {

    protected final MessageSource messageSource;

    protected AbstractDataFetcherExceptionResolver(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    @Override
    @Nullable
    protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
        CmGraphQLException gqe = (ex instanceof CmGraphQLException cge)
                ? cge
                : new CmGraphQLException(ex);
        log(gqe);
        return getGraphQLError(gqe, env);
    }
}
```
```java
// 컨슈머는 동일하게 @Component 하나만 두��� 끝 (Configuration 메소드 불필요)
@Component("graphQlDataFetcherExceptionResolver")
public class GraphQlDataFetcherExceptionResolver extends AbstractDataFetcherExceptionResolver {
    public GraphQlDataFetcherExceptionResolver(MessageSource messageSource) { super(messageSource); }
}
```
> `DataFetcherExceptionResolverAdapter`는 spring-graphql 1.2+에서 제공하는 표준 베이스 클래스��니다. `resolveToSingleError/resolveToMultipleErrors` 훅을 제공하므로 `@Bean` 선언 없이 컨트롤러에 위임됩니다.

**기대 효과**
- 다국어/에러코드/errorId/msgArgs가 모든 도메인 서버에서 일관되게 동작
- 동작을 위해 도메인 서버에서 별도 `@Configuration`을 강제하던 잘못된 패턴 제거

---

### H-2. `getMessage()` 이중 HTML 인코딩 버그

| 항목 | 내용 |
|---|---|
| 대상 | `AbstractDataFetcherExceptionResolver#getMessage()`(L95-126) + `getGraphQLError()`(L134-150), `CmGraphQLException#getMessage()`(L46-61) |
| 카테고리 | Exception Handling & Reliability, 보안 |
| 문제 | 1) `CmGraphQLException#getMessage()`은 `Encode.forHtml()`을 적용해 HTML 인코딩된 문자열을 반환합니다. 2) `AbstractDataFetcherExceptionResolver.getMessage(gqe, locale)`은 cause가 `CmException`이 아닐 때 위 인코딩된 문자열을 그대로 반환합니다. 3) `getGraphQLError()`는 이 값을 다시 `Encode.forHtml()`로 감쌉니다. → 사용자에게 `&amp;lt;b&amp;gt;`처럼 두 번 인코딩된 문자열이 노출됩니다. |
| 영향 | 다국어 메시지(특히 `<b>`, `<i>` 등 HTML ���그를 의도적으로 포함하는 케이스)에서 정상 렌더링 실패, 보안 감사로그상 잘못된 데이터 형태 유입. |

**Before**
```java
// CmGraphQLException
@Override
public String getMessage() {                       // 이미 Encode.forHtml 적용
    ...
    return message != null ? Encode.forHtml(message) : "error!";
}
// AbstractDataFetcherExceptionResolver
protected String getMessage(CmGraphQLException gqe, Locale locale) {
    Throwable t = gqe.getCause();
    if (!(t instanceof CmException)) {
        return gqe.getMessage();                   // 인코딩된 값 그대로
    }
    ...
}
protected GraphQLError getGraphQLError(CmGraphQLException gqe, DataFetchingEnvironment env) {
    String message = Encode.forHtml(getMessage(gqe, locale));   // ❌ 이중 인코딩
    ...
}
```

**After — 인코딩 책임을 단일 지점에 집중**
```java
// CmGraphQLException : 원본을 노출 (XSS 인코딩은 출력 직전 1회만)
@Override
public String getMessage() { return unwrappedMessage(); }   // raw

private String unwrappedMessage() {
    if (e == null) return "error!";
    return (e instanceof CmException cbe)
            ? Optional.ofNullable(cbe.getMessage()).orElse(cbe.getErrorId())
            : Optional.ofNullable(e.getMessage()).orElse("error!");
}

// AbstractDataFetcherExceptionResolver
protected String getMessage(CmGraphQLException gqe, Locale locale) {
    Throwable t = gqe.getCause();
    String raw = (t instanceof CmException cbs && cbs.getMsgId() != null)
            ? resolveLocalized(cbs, gqe.getMessage(), locale)
            : gqe.getMessage();                       // raw
    return Encode.forHtml(raw);                       // 인코딩 1회
}
protected GraphQLError getGraphQLError(CmGraphQLException gqe, DataFetchingEnvironment env) {
    String message = getMessage(gqe, env.getLocale()); // 별도 인코딩 호출 제거
    ...
}
```

**기대 효과**
- HTML 이스케이��가 정확히 1회만 적용되어 의도된 마크업이 정상 출력
- 메시지/로깅 정책이 "원본은 raw, 클라이언트 출력 직전 인코딩"으로 일원화

---

### H-3. `GqlSchemaMappingAspect` — 매 요청마다 GQL path 재계산

| 항목 | 내용 |
|---|---|
| 대상 | `com.nowone.cm.graphql.controller.GqlSchemaMappingAspect#aroundSchemaMapping()` (L37-92) |
| 카테고리 | 성능 / 효율성 |
| 문제 | `typeName`(클래스 레벨 `@SchemaMapping` 조회)과 `field`(메서드 레벨 `@SchemaMapping` 조회)를 리플렉션으로 매 요청마다 계산합니다. 또 그 결과를 `accessChecker.check()`의 인자로만 소비하고 버립니다. |
| 영향 | 핫패스에서 불필요한 `getAnnotation`/`getSimpleName` 호출이 매번 발생. 권한 검사 결과를 캐싱하지 않아 동일 사용자의 동일 요청을 매번 DB/캐시 hit 해야 함. |

**Before**
```java
@Around("@annotation(org.springframework.graphql.data.method.annotation.SchemaMapping)")
public Object aroundSchemaMapping(ProceedingJoinPoint joinPoint) throws Throwable {
    MethodSignature signature = (MethodSignature) joinPoint.getSignature();
    Method method = signature.getMethod();
    SchemaMapping methodMapping = method.getAnnotation(SchemaMapping.class);   // 매번
    String field = methodMapping != null ? methodMapping.field() : method.getName();
    Class<?> targetClass = joinPoint.getTarget().getClass();
    SchemaMapping classMapping = targetClass.getAnnotation(SchemaMapping.class);  // 매번
    String typeName = classMapping != null ? classMapping.typeName() : targetClass.getSimpleName();
    String gqlPath = "GQL:" + typeName + "." + field;
    ...
    accessChecker.check(userInfo.getCompOid(), userInfo.getOid(), gqlPath);
    ...
}
```

**After — 클래스의 정적 메타 캐시 + 권한 결과 캐시**
```java
public class GqlSchemaMappingAspect {

    private final ConcurrentHashMap<Class<?>, String> pathCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Method, String> fieldCache = new ConcurrentHashMap<>();

    private String resolveGqlPath(ProceedingJoinPoint jp) {
        Class<?> target = jp.getTarget().getClass();
        String typeName = pathCache.computeIfAbsent(target, t -> {
            SchemaMapping ann = t.getAnnotation(SchemaMapping.class);
            return (ann != null && !ann.typeName().isBlank()) ? ann.typeName() : t.getSimpleName();
        });
        String field = fieldCache.computeIfAbsent(((MethodSignature) jp.getSignature()).getMethod(), m -> {
            SchemaMapping ann = m.getAnnotation(SchemaMapping.class);
            return (ann != null && !ann.field().isBlank()) ? ann.field() : m.getName();
        });
        return "GQL:" + typeName + "." + field;
    }

    public Object aroundSchemaMapping(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!loggedInfoInterService.isLogin()) {
            throw new CmGraphQLException(new CmException(CmErrorCode.NOT_LOGIN));
        }
        CmUserInfo userInfo = loggedInfoInterService.loginUser();
        String gqlPath = resolveGqlPath(joinPoint);
        if (!accessChecker.check(userInfo.getCompOid(), userInfo.getOid(), gqlPath)) {
            log.error("Access denied gqlpath: {}", gqlPath);
            throw new CmGraphQLException(new CmException(CmErrorCode.ACCESS_DENIED));
        }
        return joinPoint.proceed();
    }
}
```
> 권한 검사 자체가 비싸다면 `CmAccessChecker#check`에 `@Cacheable`을 적용하고 `key = "(#compOid, #userOid, #requestPath)"` 정도의 복합 키를 쓰는 것을 권장.

**기대 효과**
- 클래스/메서드 단위의 리플렉션 호출이 클래스 1회 / 메서��� 1회로 축소 (N회 → 1회)
- 권한 결과를 캐싱하면 동일 사용자의 반복 호출에서 DB/원격 호출 제거

---

### H-4. `graphql.GraphQLException`은 graphql-java 14.0부터 Deprecated

| 항목 | 내용 |
|---|---|
| 대상 | `com.nowone.cm.graphql.exception.CmGraphQLException extends GraphQLException` (L34) |
| 카테고리 | Modern Java & Spring Best Practices |
| 문제 | `graphql.GraphQLException`은 graphql-java 14.0부터 `@Deprecated` 표시되어 있으며, "직접 `GraphQLError`를 구현하라"는 가이드로 대체되었습니다. 현재는 단순히 `getCause()` 접근을 위해 `super(cause)`만 호출하고 있어 상속의 이점이 없습니다. |
| 영향 | 다음 graphql-java 메이저 업그레이드에서 컴파일 경고/오류 가능. |

**Before**
```java
public class CmGraphQLException extends GraphQLException {   // ❌ deprecated
    protected Throwable e;
    public CmGraphQLException(Throwable e) { super(e); this.e = e; }
    ...
}
```

**After — `RuntimeException` + `GraphQLError` 구현으로 변경**
```java
public class CmGraphQLException extends RuntimeException implements GraphQLError {

    private final Throwable causeRef;

    public CmGraphQLException(Throwable e) {
        super(e);
        this.causeRef = e;
    }

    @Override public String getMessage() { return unwrappedMessage(causeRef); }

    @Override public List<SourceLocation> getLocations() { return null; }
    @Override public ErrorClassification getErrorType() { return ErrorType.DataFetchingException; }
    @Override public Map<String, Object> getExtensions() { return getExtensionsMap(); }
    // ...
}
```
> spring-graphql 1.2+ 컨트롤러 코드에서는 `GraphQLError`를 직접 구현한 예외를 던지면 `DataFetcherExceptionResolver`가 그대로 직렬화해줍니다.

**기대 효과**
- Deprecated API 회피. graphql-java 23.x, 24.x로의 업그레이드 차단 요소 제거.

---

### H-5. `GqlBatchLoadHelper.loadChildList()` — IN절을 매번 JSON 직렬화/역직렬화

| 항목 | 내용 |
|---|---|
| 대상 | `com.nowone.cm.graphql.controller.GqlBatchLoadHelper#loadChildList()` (L38-77) |
| 카테고리 | 성능 / 효율성 |
| 문제 | 부모가 2개 이상일 때 `List<String> oidList → JsonUtil.objectToString → IN절 keyword`, 검색 결과를 받을 때는 `JsonUtil.toStringList(keyword)`로 다시 역직렬화합니다. 매 호출마다 Gson 직렬화/역직렬화 비용 발생 + 테스트도 구현 디테일(JSON 문자열)에 결합됩니다. |
| 영향 | 부모 수가 많아질수록 직렬화/역직렬화 비용이 선형 증가. |

**Before**
```java
} else {
    List<String> oidList = dtoList.stream().map(parentOidGetter).collect(Collectors.toList());
    spBuilder.addColumn(fkColumnName, JsonUtil.objectToString(oidList), OpType.IN);
}
```

**After — IN절은 List 그대로 전달 + 어댑터 레벨에서 처리**
```java
List<String> oidList = dtoList.stream().map(parentOidGetter).toList();
if (oidList.size() == 1) {
    spBuilder.addColumn(fkColumnName, oidList.get(0), OpType.EQUAL);
} else {
    spBuilder.addColumn(fkColumnName, oidList, OpType.IN);   // List<String> 직접
}
```
> 어댑터(`DefaultMapDataAdapter`/`*JPAAdapter`)는 이미 `IN` 연산에서 컬렉션을 받도록 정규화되어 있습니다. 만약 내부 표현이 String으로 강제된다면 `OpType.IN`을 `OpType.EQUAL`로 분해해 `OR` 체인을 구성하는 방향이 더 안전합니다.

**기대 효과**
- JSON 직렬화/역직렬화 비용 제거
- 테스트가 `JsonUtil.toStringList(...)`로 구현 디테일을 검증하던 결합도 제거

---

## 3. 🟠 Medium Priority

### M-1. `CmDocumentGraphqlInterceptor` — Reactor `Context`를 단순 key-value 저장소로 남용

| 항목 | 내용 |
|---|---|
| 대상 | `com.nowone.cm.graphql.filter.CmDocumentGraphqlInterceptor` (L9-19) |
| 카테고리 | 코드 악취, 가독성 |
| 문제 | Reactor의 `Context`는 단순 Map이 아니라서 다음과 같은 문제가 있습니다. 1) 키가 문자열 리터럴("Document", "Variables")로 관리되어 오타에 취약. 2) GraphQL 요청 한 건당 document/variables는 `WebGraphQlRequest`에서 이미 접근 가능하므로 컨텍스트에 복제해서 내려갈 이유가 약함. 3) `// TODO Auto-generated method stub` 잔존. |
| 영향 | 코드의도와 동작 불일치 가능성, 후속 개발자가 사용처를 찾을 때 헤매게 됨. |

**Before**
```java
public class CmDocumentGraphqlInterceptor implements WebGraphQlInterceptor {
    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        // TODO Auto-generated method stub
        return chain.next(request)
                .contextWrite(Context.of("Document", request.getDocument()))    // ❌ 매직 스트링
                .contextWrite(Context.of("Variables", request.getVariables()));
    }
}
```

**After — `WebGraphQlInterceptor` 표준 시그니처를 따르고 사용처를 명확히**
```java
public class CmDocumentGraphqlInterceptor implements WebGraphQlInterceptor {

    public static final String CTX_DOCUMENT = "gql.document";
    public static final String CTX_VARIABLES = "gql.variables";

    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        return chain.next(request)
                .contextWrite(Context.of(CTX_DOCUMENT, request.getDocument()))
                .contextWrite(Context.of(CTX_VARIABLES, request.getVariables()));
    }
}
```
> 더 권장되는 패턴은 `WebGraphQlInterceptor.decorate(...)`로 `RequestAttributes`나 `GraphQLContext`에 직접 넣는 것입니다. 굳이 Reactor Context를 쓸 필요가 없다면 인터셉터 자체를 제거할 수도 있습니다.

**기대 효과**
- 매직 스트링 제거, TODO 정리
- 사용처에서 `Context.get(CmDocumentGraphqlInterceptor.CTX_DOCUMENT)`로 타입 안전한 접근

---

### M-2. `AbstractDataFetcherExceptionResolver#log()` 4중 오버로드

| 항목 | 내용 |
|---|---|
| 대상 | `AbstractDataFetcherExceptionResolver#log(CmException)`, `log(CmException, String)`, `log(Throwable)`, `log(Throwable, String)` (L61-87) |
| 카테고리 | 코드 악취, 가독성 |
| 문제 | 거의 모든 호출 지점이 `log(gqe)` 또는 `log(ex)` 한 줄이며, `msg`를 직접 넘기는 호출은 0건입니다. 4개의 오버로드는 유지보수 비용만 발생시킵니다. |
| 영향 | 가독성 저하, 시그니처 추가 시 일관성 깨짐. |

**Before**
```java
protected void log(CmException e) { log(e, null); }
protected void log(CmException e, String msg) { logger.error(this.getLogMsg(e, msg), e); }
protected void log(Throwable e) { log(e, null); }
protected void log(Throwable e, String msg) { logger.error(this.getLogMsg(e, msg), e); }
```

**After**
```java
protected void log(Throwable e) {
    logger.error(getLogMsg(e, null), e);
}
// (필요 시) 메시지 prefix가 필요한 경우
protected void log(Throwable e, String prefix) {
    logger.error("{}{}", prefix == null ? "" : prefix + " ", getLogMsg(e, null), e);
}
```

**기대 효과**
- 오버로드 4→1~2개로 축소, 호출부도 1개 시그니처�� 통일
- 실제 호출 코드 변경은 0건 (사용처는 `log(gqe)` / `log(ex)`만 존재)

---

### M-3. `GqlSchemaMappingAspect`의 `@Around`가 `throws Throwable`을 시그니처로 사용

| 항목 | 내용 |
|---|---|
| 대상 | `GqlSchemaMappingAspect#aroundSchemaMapping()` (L38) |
| 카테고리 | Modern Java & Spring Best Practices, 예외 처리 |
| 문제 | AspectJ API는 `throws Throwable`을 요구하지만, 본 메서드 안에서 `proceed()`만 그대로 호출하므로 `Throwable` 자체는 외부로 노출될 필요가 ��습니다. 또한 향후 `Mono`/`Flux`를 반환하는 컨트롤러 메서드가 늘어날 경우, 동기 Advice가 reactive 체인을 끊지 않도록 별도 처리가 필요합니다. |
| 영향 | 호출자 입장에서 `Throwable`까지 catch하게 되어 의도치 않은 예외 누출 가능. |

**Before**
```java
public Object aroundSchemaMapping(ProceedingJoinPoint joinPoint) throws Throwable { ... }
```

**After — checked exception은 도메인 예외로 래핑**
```java
public Object aroundSchemaMapping(ProceedingJoinPoint joinPoint) {
    try {
        // ... 본 로직
        return joinPoint.proceed();
    } catch (CmException e) {
        throw new CmGraphQLException(e);
    } catch (Throwable t) {
        throw new CmGraphQLException(new CmException(CmErrorCode.COMMON_ERROR, t));
    }
}
```

**기대 효과**
- 호출자 시그니처에서 `throws Throwable` 제거
- 모든 비-도메인 예외도 `CmGraphQLException`으로 감싸 일관된 에러 포맷 보장

---

### M-4. `GqlSchemaMappingAspect`에 죽은 코드(주석 처리된 메소드) 잔존

| 항목 | 내용 |
|---|---|
| 대상 | `GqlSchemaMappingAspect` L80-89, L94-124 |
| 카테고리 | 코드 악취, 가독성 |
| 문제 | 사용되지 않는 `findDataFetchingEnvironment` / `toDotPath` 코드와, 더 이상 사용하지 않는 `DataFetchingEnvironment` 기반 분기 코드가 주석으로 남아 있어 코드 노이즈가 큽니다. |
| 영향 | 코드 가독성 저하, "왜 지우지 않았지?"라는 의문 유발. |

**After**
```java
public class GqlSchemaMappingAspect {
    // 클래스 단위의 path 캐시, isLogin 체크, accessChecker.check, joinPoint.proceed() 만 남김
    // 불필요한 주석 블록은 git blame으로 충분히 추적 가능하므로 제거
}
```

---

### M-5. 매직 스트링 다수 (GraphQL path prefix, extMap key 등)

| 항목 | 내용 |
|---|---|
| 대상 | `AbstractDataFetcherExceptionResolver`, `CmGraphQLException`, `GqlSchemaMappingAspect`, `GqlBatchLoadHelper` 전반 |
| 카테고리 | 코드 악취, 가독성 |
| 문제 | `"GQL:"`, `"Document"`, `"Variables"`, `"itemStatus"`, `"useYn"`, `"error"`, `"message"`, `"success"`, `"msgArgs"`, `"dataMap"`, `"errorId"`, `"errorMessage"` 같은 응답 키/prefix가 리터럴로 흩어져 있습니다. |
| 영향 | 클라이언트 계약 변경 시 grep + 다중 수정 필요, 오타로 키 누락 가능. |

**After — 도메인별 상수 클래스로 추출**
```java
public final class GqlConstants {
    private GqlConstants() {}
    public static final String PATH_PREFIX = "GQL:";
    public static final String USE_YN_KEY = "useYn";
    public static final String ITEM_STATUS_COLUMN = "itemStatus";
}
public final class CmGraphQLErrorKeys {
    private CmGraphQLErrorKeys() {}
    public static final String SUCCESS = "success";
    public static final String ERROR = "error";
    public static final String MESSAGE = "message";
    public static final String MSG_ARGS = "msgArgs";
    public static final String DATA_MAP = "dataMap";
    public static final String ERROR_ID = "errorId";
}
```
> `errorId` / `errorMessage`처럼 로그 prefix가 등장한다면 `AbstractDataFetcherExceptionResolver.getLogMsg()`도 동일하게 상수화.

**기대 효과**
- 클라이언트 계약 키 변경 시 1군데 수정으로 일관성 보장
- IDE 자동완성으로 오타 차단

---

### M-6. `RootGqlController.alive()` — `@MutationMapping`에 단순 boolean 반환

| 항목 | 내용 |
|---|---|
| 대상 | `com.nowone.cm.graphql.controller.RootGqlController` (L26-29) |
| 카테고리 | Modern Java & Spring Best Practices |
| 문제 | `alive()`가 `Mutation`으로 노출되어 있는데 실제로 부수효과가 없습니다. `isAlive()` query와 의미가 중복됩니다. |
| 영향 | GraphQL ���키마에 의미 없는 Mutation이 노출되어 클라이언트/문서 오염. |

**Before**
```java
@QueryMapping
public Mono<Boolean> isAlive() { return Mono.just(true); }

@MutationMapping                              // ❌ Mutation인데 부수효과 없음
public Mono<Boolean> alive() { return Mono.just(true); }
```

**After**
```java
@QueryMapping(description = "헬스체크용 liveness probe")
public Mono<Boolean> isAlive() { return Mono.just(true); }

// @MutationMapping alive() 제거
```

**기대 효과**
- 스키마 정합성 회복, 클라이언트 혼선 차단

---

### M-7. `CmGraphQLException.getExtensionsMap()`이 무조건 새 `HashMap` 할당

| 항목 | 내용 |
|---|---|
| 대상 | `CmGraphQLException#getExtensionsMap()` (L67-94) |
| 카테고리 | 성능 / 효율성 |
| 문제 | 에러 응답을 만들 때마다 `new HashMap<>()`를 새로 만들고, 호출부(`AbstractDataFetcherExceptionResolver#getGraphQLError`)는 `message` 키를 한 번 더 put합니다. |
| 영향 | 에러는 비교적 드물지만, 매 호출마다 4~6개 엔트리 HashMap + 1번의 put 호출이 발생. |

**After — `Map.of` / `LinkedHashMap` 지연 빌드**
```java
public Map<String, Object> getExtensionsMap() {
    if (!(e instanceof CmException cbe)) {
        return Map.of("success", false);
    }
    Map<String, Object> m = new LinkedHashMap<>(8);
    m.put("success", false);
    if (cbe.getErrorId() != null)    m.put(CmGraphQLErrorKeys.ERROR, cbe.getErrorId());
    if (cbe.getMsgArgs()  != null)   m.put(CmGraphQLErrorKeys.MSG_ARGS, cbe.getMsgArgs());
    if (cbe.getMessage()  != null)   m.put(CmGraphQLErrorKeys.MESSAGE, Encode.forHtml(cbe.getMessage()));
    if (!cbe.getDataMap().isEmpty()) m.put(CmGraphQLErrorKeys.DATA_MAP, cbe.getDataMap());
    return m;
}
```

---

### M-8. `GqlBatchLoadHelper.loadChildList()` — `isAll(true)` + 메모리 잠재 위험

| 항목 | 내용 |
|---|---|
| 대상 | `GqlBatchLoadHelper#loadChildList()` (L53) |
| 카테고리 | 성능 / 효율성, 메모리 |
| 문제 | `SearchParam.Builder().isAll(true)`로 부모가 많아지면 자식 row가 메모리에 다 적재됩니다. 페이징/스트리밍이 없습니다. |
| 영향 | 부모 1만 × 자식 평균 100건 = 100만 row를 JVM에 적재할 수 있음. OOM 위험. |

**After — 부모를 청크로 쪼개 IN절**
```java
final int CHUNK = 500;
List<List<String>> chunks = chunked(oidList, CHUNK);
List<C> childList = chunks.stream()
        .map(chunk -> {
            SearchParam sp = spBuilder
                    .addColumn(fkColumnName, chunk.size() == 1 ? chunk.get(0) : chunk, OpType.IN)
                    .build();
            return childService.list(sp);
        })
        .flatMap(List::stream)
        .toList();
```

**기대 효과**
- 부모/자식 카디널리티 폭증에도 안정적인 메모리 사용
- 부모가 1건일 때 `EQUAL`로 분기하는 기존 최적화도 그대로 유지

---

### M-9. `GqlSchemaMappingAspect` — `accessChecker.check`의 결과가 캐싱되지 않음

| 항목 | 내용 |
|---|---|
| 대상 | `GqlSchemaMappingAspect#aroundSchemaMapping()` (L72) |
| 카테고리 | 성능 / 효율성 |
| 문제 | 권��� 체크는 일반적으로 DB 또는 원격 캐시 lookup을 동반합니다. 동일 (회사/사용자/경로) 조합이 매 요청마다 검사됩니다. |
| 영향 | 트래픽 증가 시 권한 lookup 비용이 선형 증가. |

**After — `CmAccessChecker` 구현체에 캐시 적용**
```java
public interface CmAccessChecker {
    @Cacheable(cacheNames = "gqlPermission", key = "#compOid + ':' + #userOid + ':' + #requestPath")
    boolean check(String compOid, String userOid, String requestPath);
}
```
> 캐시 무효화는 회사/사용자 정책 변경 시 `@CacheEvict(allEntries=true)`로 일괄 처리하거나, 그룹 단�� 키를 두어 부분 무효화.

**기대 효과**
- 동일 사용자/요청의 권한 검사 비용을 1회로 압축
- 캐시 만료 정책을 TTL로 두면 정책 변경도 자동 반영

---

### M-10. `CmGraphQlMsgXssException#toSpecification()` — graphql-java 21+에서 deprecated

| 항목 | 내용 |
|---|---|
| 대상 | `com.nowone.cm.graphql.exception.CmGraphQlMsgXssException#toSpecification()` (L58-60) |
| 카테고리 | Modern Java & Spring Best Practices |
| 문제 | graphql-java 21+에서 `GraphQLError.toSpecification()`는 deprecated. `graphql.GraphqlErrorHelper`로 위임하는 현재 코드는 이 deprecated 메소드를 그대로 노출합니다. 또한 이 클래스는 `extensions`를 위임만 하는데, 실제로 `getMessage()`에서 `Encode.forHtml`을 적용하므로 `AbstractDataFetcherExceptionResolver.getGraphQLError`와 역할이 중복됩니다. |
| 영향 | 라이브러리 업그레이드 시 컴파일 경고/오류. 사용처가 없으면 dead code. |

**After — `getMessage()` XSS 인코딩을 일관되게 처리하고 사용처를 단일화**
```java
// AbstractDataFetcherExceptionResolver.getGraphQLError 내부에서
// 항상 Encode.forHtml 적용 → CmGraphQlMsgXssException는 제거 가능
```
> 실제로 `CmGraphQlMsgXssException`을 사용처에서 import 하는 곳이 없다면 **삭제**를 권장.

**기대 효과**
- Deprecated 메소드 사용 제거
- XSS 처리 정책이 한 군데(Resolver)에 집중

---

### M-11. `GqlBatchLoadHelper` — `context.delete()` 후 동시 접근 시 일관성

| 항목 | 내용 |
|---|---|
| 대상 | `GqlBatchLoadHelper#loadChildList()` (L62-65) |
| 카테고리 | 견고성, 동시성 |
| 문제 | `context.get(statusContextKey)` → `context.delete(statusContextKey)` 패턴은 "1회 사용 후 소비" 의도이지만, 같은 키에 다른 동시 요���이 접근하면 NPE나 잘못된 분기가 발생할 수 있습니다. 또한 `get(...).equals(null)`이 아니라 `== null`로 null 체크하지 않음. |
| 영향 | 멀티테넌시 환경에서 동시 다발 호출 시 의도치 않은 동작. |

**After — Boolean 래퍼 또는 AtomicReference 사용**
```java
String itemStatus = context.get(statusContextKey);
if (itemStatus != null) {
    spBuilder.addColumn(ITEM_STATUS_COLUMN, itemStatus, OpType.EQUAL);
    // 동시성 보장: compareAndSet 패턴이 필요하다면 별도 Atomic 키 사용
    context.put(statusContextKey, null);  // delete 대신 null로 마킹 (GraphQLContext는 null 비허용이므로 ��도 키 권장)
}
```
> 더 안전하게는 컨텍스트 키를 `statusContextKey` + `_consumed`로 분리해 `consumed = true`를 마킹하는 식이 권장됩니다.

**기대 효과**
- 동시 호출 시 race condition 회피
- `delete()` 호출 대신 consumed 플래그로 의도 명확화

---

## 4. 🟢 Low Priority

### L-1. `CmDocumentGraphqlInterceptor`의 `// TODO Auto-generated method stub`

| 항목 | 내용 |
|---|---|
| 대상 | `CmDocumentGraphqlInterceptor` (L13) |
| 문제 | IDE가 자동 생성한 TODO가 남아 있어 코드 의��가 불분명. |
| 영향 | 미완성 코드로 오인. |

**After** : 메소드 시그니처가 이미 확정되었으므로 TODO 주석 제거.

---

### L-2. `getExtensions()` vs `getExtensionsMap()`의 중복

| 항목 | 내용 |
|---|---|
| 대상 | `CmGraphQLException` (L67-103) |
| ��제 | `getExtensionsMap()`은 본문 빌드 로직, `getExtensions()`는 `e` null 체크 후 위임. 두 메소드의 책임이 분리되어 있어, `AbstractDataFetcherExceptionResolver` 쪽에서 `getExtensions()`로 받은 Map에 `message`를 덮어쓰는 패턴과 결합되어 의도 파악이 어���습니다. |
| 영향 | 메시지/확장 키 정책이 분산. |

**After**
```java
@Override
public Map<String, Object> getExtensions() {
    if (e == null) return null;
    Map<String, Object> m = new LinkedHashMap<>(8);
    m.put("success", false);
    if (e instanceof CmException cbe) {
        if (cbe.getErrorId() != null)  m.put(CmGraphQLErrorKeys.ERROR, cbe.getErrorId());
        if (cbe.getMsgArgs()  != null) m.put(CmGraphQLErrorKeys.MSG_ARGS, cbe.getMsgArgs());
        if (!cbe.getDataMap().isEmpty()) m.put(CmGraphQLErrorKeys.DATA_MAP, cbe.getDataMap());
    }
    return m;
}
```
> 메시지(다국어) 키는 호출자(`AbstractDataFetcherExceptionResolver.getGraphQLError`)가 단독으로 put하도록 책임을 일원화.

**기대 효과**
- "message" 키 책임이 한 곳에 집중
- "success" 등 메타 키와 다국어 키의 경계가 명확

---

### L-3. 명명 규칙 일관성 (`loggedInfoInterService`)

| 항목 | 내용 |
|---|---|
| 대상 | `AbstractBaseMutationGqlController` (L20), `AbstractBaseQueryGqlController` (L22), `GqlSchemaMappingAspect` (L28) |
| ��제 | 변수명이 `loggedInfoInterService`로 약간 어색합니다. "Inter" 접미사가 "inter service"의 잔재인 듯합니다. 또한 protected field는 `lowerCamelCase`로 두되, `@NonNull` 표시가 없으면 호출자에게 nullable처럼 보일 수 있습니다. |
| 영향 | 코드 가독성/일관성 저하. |

**After**
```java
protected final LoggedInfoService loginInfoService;
```
> Lombok `@RequiredArgsConstructor`로 생성자 자동화 + `@NonNull` 명시

---

### L-4. 불필요한 null 체크

| 항목 | 내용 |
|---|---|
| 대상 | `AbstractDataFetcherExceptionResolver#getGraphQLError()` (L141-144) |
| 문제 | `if (message != null && extMap != null)`은 null 가드인데, `extMap.put` 자체가 null safe(ConcurrentHashMap은 NPE). null 체크 비용보다 가독성 저하가 큼. |
| 영향 | 가독성/의도 모호. |

**After**
```java
if (extMap != null && message != null) {
    extMap.put(CmGraphQLErrorKeys.MESSAGE, message);
}
```

---

### L-5. `getLogMsg`의 `String +=` 누적

| 항목 | 내용 |
|---|---|
| 대상 | `AbstractDataFetcherExceptionResolver#getLogMsg()` (L39-55) |
| 문��� | 짧은 문자열이라 성능 영향은 없지만, 모던 자바에서는 `String.format` 또는 `text block`이 더 의도가 명확. |
| 영향 | 스타일. |

**After**
```java
protected String getLogMsg(Throwable e, String msg) {
    String prefix = (e instanceof CmException cbe) ? "errorCode:" + cbe.getErrorId()
                                                    : "Exception:" + e.getClass().getSimpleName();
    String detail = (msg != null) ? msg : e.getMessage();
    return detail == null ? prefix : prefix + ": errorMessage:" + detail;
}
```

---

### L-6. `GqlSchemaMappingAspect`의 클래스 단위 `@SchemaMapping` 검사 누락 가능��

| 항목 | 내용 |
|---|---|
| 대상 | `GqlSchemaMappingAspect#aroundSchemaMapping()` (L53) |
| 문제 | 컨트롤러가 인터페이스 기반(예: `AbstractBaseMutationGqlController`)이고, 실제 컨크리트 클래스가 `@SchemaMapping(typeName=...)`을 갖는 경우, `targetClass.getSimpleName()`이 `AbstractBaseMutationGqlController`로 잡힐 수 있습니다. |
| 영향 | `AmRoleMutation` 같은 정식 typeName을 못 잡고 `AbstractBaseMutationGqlController`가 들어가 잘못된 권한 key 생성. |

**After — `UserClass` 해석**
```java
Class<?> target = jp.getTarget().getClass();
SchemaMapping ann = AnnotationUtils.findAnnotation(target, SchemaMapping.class);  // 상속 메타까지 탐색
String typeName = (ann != null && !ann.typeName().isBlank()) ? ann.typeName() : target.getSimpleName();
```
> `AnnotationUtils.findAnnotation`은 Spring의 유틸로, 인터페이스/슈퍼클래스의 어노테이션까지 재귀 탐색합니다.

**기대 효과**
- 추상 베이스 컨트롤러를 상속한 컨크리트 클래스의 `@SchemaMapping(typeName=...)`이 정확히 반영

---

### L-7. `SchemaMappingAspect`/`BatchLoadHelper`의 null-safety (`@NonNull`/`@Nullable` 부재)

| 항목 | 내용 |
|---|---|
| 대상 | `GqlSchemaMappingAspect.aroundSchemaMapping`, `GqlBatchLoadHelper.loadChildList` |
| 문제 | 어떤 매개변수가 null 가능/불가인지 명시가 없어, 호출자 입장에서 방어 코드가 중복됩니다. |
| 영향 | JSR-305 정적 분석 툴 / Kotlin 상호운용성 저하. |

**After**
```java
public static <P, C> Mono<Map<P, List<C>>> loadChildList(
        @NonNull Set<P> parents,
        @NonNull GraphQLContext context,
        @NonNull String statusContextKey,
        @NonNull String fkColumnName,
        @NonNull GqlService<C, ?> childService,
        @NonNull Function<P, String> parentOidGetter,
        @NonNull Function<C, String> childFkGetter) { ... }
```

---

## 5. 심각도별 요약

| ID | 제목 | 카테고리 | 대상 파일 | 라인 |
|----|------|----------|-----------|------|
| H-1 | `@Bean` 메소드 미작동 디자인 결함 | Exception, Best Practice | `AbstractDataFetcherExceptionResolver` | L152-170 |
| H-2 | `getMessage()` 이중 HTML 인코딩 | Exception, 보��� | `AbstractDataFetcherExceptionResolver`, `CmGraphQLException` | L95-150, L46-61 |
| H-3 | GQL path 매 요청 재계산 | 성능 | `GqlSchemaMappingAspect` | L37-92 |
| H-4 | `graphql.GraphQLException` deprecated | Best Practice | `CmGraphQLException` | L34 |
| H-5 | IN절 JSON 직렬화/역직렬화 | 성능 | `GqlBatchLoadHelper` | L38-77 |
| M-1 | Reactor Context 매직 스트링 남용 | 가독성 | `CmDocumentGraphqlInterceptor` | L9-19 |
| M-2 | `log()` 4중 오버로드 | 가독성 | `AbstractDataFetcherExceptionResolver` | L61-87 |
| M-3 | `@Around` `throws Throwable` | Best Practice | `GqlSchemaMappingAspect` | L38 |
| M-4 | Aspect 죽은 코드 잔존 | 가독성 | `GqlSchemaMappingAspect` | L80-124 |
| M-5 | 매직 스트링 다수 | 가독성 | 전체 | 다수 |
| M-6 | `RootGqlController.alive()` ��못된 시그니처 | Best Practice | `RootGqlController` | L26-29 |
| M-7 | `getExtensionsMap()` 매 호출 HashMap 할당 | 성능 | `CmGraphQLException` | L67-94 |
| M-8 | `isAll(true)` 메모리 위험 | 성능/메모리 | `GqlBatchLoadHelper` | L53 |
| M-9 | `accessChecker` 결과 미캐싱 | 성능 | `GqlSchemaMappingAspect` | L72 |
| M-10 | `toSpecification()` deprecated | Best Practice | `CmGraphQlMsgXssException` | L58-60 |
| M-11 | `context.delete()` 동시성 | 견고성 | `GqlBatchLoadHelper` | L62-65 |
| L-1 | `// TODO Auto-generated` 잔존 | 가독성 | `CmDocumentGraphqlInterceptor` | L13 |
| L-2 | `getExtensions`/`getExtensionsMap` 중복 | 가독성 | `CmGraphQLException` | L67-103 |
| L-3 | `loggedInfoInterService` 명명 | 가독성 | `AbstractBase*Muation/QueryGqlController` | 다수 |
| L-4 | 불필요한 null 체크 | 가독성 | `AbstractDataFetcherExceptionResolver` | L141-144 |
| L-5 | `String +=` 누적 | 스타일 | `AbstractDataFetcherExceptionResolver` | L39-55 |
| L-6 | `@SchemaMapping` 클래스 단위 누락 가능 | 견고성 | `GqlSchemaMappingAspect` | L53 |
| L-7 | `@NonNull`/`@Nullable` 부재 | 견고성 | `GqlSchemaMappingAspect`, `GqlBatchLoadHelper` | 다수 |

---

## 6. 권장 작업 순서 (로드맵)

| 순서 | 작업 | 이유 |
|---|---|---|
| 1 | H-2 (이중 인코딩 버그) | 즉시 사용자에게 잘못된 메시지 노출. 회귀 위험 ↑ |
| 2 | H-1 (`@Bean` 미작동) | 다국어/에러 객체 확장이 실제로 동작하지 않는 잠재적 결함 |
| 3 | H-3 + M-9 (path/권한 캐싱) | 가장 큰 성능 임팩트 |
| 4 | H-4 (deprecated 상속 제거) | 향후 graphql-java 업그레이드 차단 해제 |
| 5 | H-5, M-8 (BatchLoad 최적화/청킹) | 데이터 폭증 안전성 |
| 6 | M-3, M-4, M-5 (Aspect 정리/매직 스트링 상수화) | 가독성/계약 일관성 |
| 7 | L-1~L-7 (코드 정리) | 부수적, 큰 리스크 없음 |

---

## 7. 부록 — 참고 자료

### 7.1 외부 라이브러리 API
- **spring-graphql 2.0.4** : `DataFetcherExceptionResolverAdapter` (1.2+ 도입), `DataFetcherExceptionResolver.forSingleError` (deprecated 아님, 단 Adapter 권장)
- **graphql-java 23.x** : `GraphQLError.toSpecification()` deprecated (21+), `GraphQLException` deprecated (14+)
- **Reactor Context** : 단순 key-value가 아닌 ���텍스트 전파용 immutable 컨테이너

### 7.2 변경 영향 범위 (컨슈머)
- `AbstractDataFetcherExceptionResolver` 상속: **am, flm, hr, corp, ct, login, share, sync, mvc-server (admin, admin-msa)** 등 10+ 모듈
- `GqlSchemaMappingAspect` 사용: `now-mvc-server/now-admin-mvc-server`의 `SecurityConfig`
- `AbstractBaseMutationGqlController` / `AbstractBaseQueryGqlController` 상속: 도메인별 컨트롤러 다수
- `GqlBatchLoadHelper` 사용: 도메인별 `@SchemaMapping` 다수

### 7.3 후속 작업
- 본 보고서를 토대로 `task_m{xx}_{nn}.md`(수행 계획서) 및 `task_m{xx}_{nn}_impl.md`(구현 계획서) 작성 필요
- `now-cm-gen` 템플릿도 동일 패턴이 적용되어 있어 함께 점검 필요 (`now-cm/now-cm-gen/project_template`, `now-cm/now-cm-gen/source/...`)
- 본 분석 결과에 대한 후속 질문이나 우선순위 조정은 작업지시자에게 보고

---

## 8. 변경 이력

| 일자 | 작성자 | 변경 내용 |
|------|--------|-----------|
| 2026-10-06 | AI Agent | 초안 작성 (정적 분석 결과 정리) |
