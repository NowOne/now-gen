# Stage 1 완료 보고서 — #60 (task_m100_60)

| 항목 | 값 |
|---|---|
| 단계 | Stage 1 — 추상 클래스 구조 변경 + 단위 테스트 |
| 이��� | #60 [COMMON] Graphql Exception Resolver 재구성 (H-1) |
| 수행 계획서 | `aiworks/plans/task_m100_60.md` |
| 구현 계획서 | `aiworks/plans/task_m100_60_impl.md` |
| 작업 브랜치 | `local/task60` |
| 보고서 작성일 | 2026-10-06 |

## 1. 산출물

### 1.1 소스 변경

**파일**: `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolver.java`

| 변경 사항 | Before | After |
|---|---|---|
| 클래스 선언 | `public abstract class AbstractDataFetcherExceptionResolver` | `public abstract class AbstractDataFetcherExceptionResolver extends DataFetcherExceptionResolverAdapter` |
| import | `org.springframework.context.annotation.Bean` | (제거) |
| import | `org.springframework.graphql.execution.DataFetcherExceptionResolver` | (제거) |
| import | — | `org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter` |
| 메소드 | `@Bean DataFetcherExceptionResolver exceptionResolver()` (L152-170) | (제거) |
| 메소드 | — | `@Override protected GraphQLError resolveToSingleError(Throwable, DataFetchingEnvironment)` |
| Javadoc | — | 클래스 단위 Javadoc 추가 (목적·구조 훅 설명) |

**해결 메커니즘**:
- `DataFetcherExceptionResolverAdapter`는 spring-graphql 1.2+의 표준 베이스 클래스로, `resolveToSingleError(Throwable, DataFetchingEnvironment)` 또는 `resolveToMultipleErrors(Throwable, DataFetchingEnvironment)`를 오버라이드하면 자동으로 spring-graphql의 `DataFetcherExceptionResolver` 체인에 등록된다.
- 모든 컨슈머는 기존과 동일하게 `@Component`로만 등록하면 된다. 별��의 `@Bean` 선언 불필요.
- 분기 정책: `CmGraphQLException` → `getGraphQLError` 직접 호출, `GraphQLError` (Throwable) → 그대로 반환, 그 외 → `new CmGraphQLException(ex)` 래핑 후 `getGraphQLError` 호출. 원본 `@Bean` 메소드와 의미상 동일.

### 1.2 신규 단위 테스트

**파일**: `now-cm/now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolverTest.java`

| 테스트 케이스 | 검증 내용 |
|---|---|
| `shouldReturnGraphQLError_whenCmGraphQLException` | `CmGraphQLException` 입력 시 1번 분기(`getGraphQLError` 직접 호출) |
| `shouldWrapCmException_whenNotGraphQL` | 일반 `CmException` 입력 시 3번 분기(`new CmGraphQLException(ex)` 래핑) |
| `shouldWrapGenericException_whenNotCmException` | `IllegalArgumentException` 입력 시 3번 분기 |
| 미커버: `GraphQLError` 분기 | Throwable+GraphQLError 구현체(`ExceptionWhileDataFetching` 등)에만 해당하므로 통합 테스트로 검증. `GraphqlErrorBuilder.build()`는 Throwable이 아닌 GraphQLError�� 반환하여 단위 테스트로는 검증 불가. |

**테스트 구현 전략**:
- `getGraphQLError(CmGraphQLException, DataFetchingEnvironment)`는 `GraphqlErrorBuilder.newError(env)`를 호출해 완전한 `DataFetchingEnvironment` 스텁이 필요하므로, 테스트 전용 `MinimalResolver`가 `getGraphQLError`를 단순화해 dispatch 분기만 검증���다.
- `DataFetchingEnvironment`는 graphql-java 23.x에서 인터페이스 메서드 수가 매우 많아(20+) 직접 구현 대신 Mockito mock + LENIENT strictness 사용.
- 다국어 메시지는 `StaticMessageSource`로 stub하여 Mockito strict stubbing 회피.

## 2. 검증 결���

### 2.1 컴파일

```bash
$ ./gradlew :now-cm:now-cm-graphql:compileJava
BUILD SUCCESSFUL
```

### 2.2 테스트

```bash
$ ./gradlew :now-cm:now-cm-graphql:test
BUILD SUCCESSFUL
```

| 항목 | 값 |
|---|---|
| 전체 테스트 | 3 |
| 성공 | 3 |
| 실패 | 0 |
| 스킵 | 0 |
| 소요 | 0.340s |

### 2.3 Spotless 포맷

```bash
$ ./gradlew :now-cm:now-cm-graphql:spotlessApply
BUILD SUCCESSFUL

$ ./gradlew :now-cm:now-cm-graphql:spotlessJavaCheck
BUILD SUCCESSFUL
```

### 2.4 전체 모듈 build

```bash
$ ./gradlew :now-cm:now-cm-graphql:build
BUILD SUCCESSFUL in 10s
10 actionable tasks: 4 executed, 6 up-to-DATE
```

## 3. 회귀 검증

| 항목 | 결과 |
|---|---|
| 기존 `GqlSchemaMappingAspectTest` | (이 모듈에 없음 — `now-cm-graphql-controller` 모듈에 존재) Stage 2에서 검증 |
| 기존 `GqlBatchLoadHelperTest` | (이 모듈에 없음 — `now-cm-graphql-controller` 모듈에 존재) Stage 2에서 검증 |
| 다른 신규/회귀 | 없음 |

## 4. 특이사항

1. **`DataFetcherExceptionResolverAdapter`의 `@Nullable` 어노테이션**: 본 프로젝트는 `@Nullable` 계열 어노테이션(`org.springframework.lang.Nullable`, `org.jspecify.annotations.Nullable`)을 사용하지 않는다. 따라서 `resolveToSingleError` 시그니처에서 `@Nullable`을 명시하지 않았다. 컴파일에는 영향 없음.

2. **테스트의 deprecation 경고**: `SimpleGraphQLError#toSpecification()`은 graphql-java 21+에��� deprecated이다. 분석 보고서(M-10)에서 별도 이슈로 분리한 항목이며, 본 PR 범위 밖이므로 그대로 둔다. 운영 코드가 아닌 테스트 한정으로 사용.

3. **`GraphQLError` 분기 검증 미커버**: 원본 `@Bean` 메소드의 3분기 중 2번 분기(`ex instanceof GraphQLError` → `(GraphQLError) ex` 직접 반환)는 Throwable이면서 동시에 GraphQLError인 구��체에서만 발동한다. Spring-graphql 2.0+에서 이 경우는 주로 graphql-java 내부(`ExceptionWhileDataFetching`)에서 발생하므로, 통합 테스트(`@SpringBootTest` + 실제 GraphQL 요청)로 검증하는 것이 적절. 단위 테스���로는 mock 비용이 높아 본 Stage에서는 제외.

## 5. 다음 단계

- **Stage 2**: 영향 받는 10+ 컨슈머 모듈(`now-am`, `now-flm`, `now-hr`, `now-corp`, `now-ct`, `now-login`, `now-share`, `now-sync`, `now-mvc-server` 등)의 `build` 검증 + `now-cm-gen` 템플릿 빌드 검증.
- **Stage 3**: 최종 보고서·todo 갱신·merge 준비.

## 6. 커밋

| 항목 | 값 |
|---|---|
| 커밋 해시 | (Stage 1 종료 시점에 기재) |
| 커밋 메시�� | `[task_m100_60 stage1] AbstractDataFetcherExceptionResolver 구조 변경` |
| 변경 파일 | 2 (소스 1, 테스트 1) |
| 라인 | +130 / -28 (대략) |
