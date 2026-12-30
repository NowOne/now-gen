# Stage 1 ���료 보고서 — #63 (task_m100_63)

| 항목 | 값 |
|---|---|
| 단계 | Stage 1 — 소스 변경 + 클래스 삭제 + 단위 테스트 + 영향 컨슈머 모듈 빌드 |
| 이슈 | #63 [COMMON] graphql-java Deprecated API 제거 (H-4 + M-10) |
| 수행 계획서 | `aiworks/plans/task_m100_63.md` |
| 구현 계획서 | `aiworks/plans/task_m100_63_impl.md` |
| 작업 브랜치 | `local/task63` |
| 보고서 작성일 | 2026-10-06 |

## 1. 산출물

### 1.1 소스 변경

**파일 1**: `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/CmGraphQLException.java`

| 변경 | Before | After |
|---|---|---|
| 클래스 선언 | `public class CmGraphQLException extends GraphQLException` | `public class CmGraphQLException extends RuntimeException implements GraphQLError` |
| import | `graphql.GraphQLException` | (제거) |
| import | — | `graphql.ErrorClassification`, `graphql.ErrorType`, `graphql.GraphQLError`, `graphql.language.SourceLocation`, `java.util.List` 추가 |
| `super(e)` | `GraphQLException(Throwable)` | `RuntimeException(Throwable)` (동일 시그니처, 정상 동작) |
| 신규 메소드 | — | `@Override public List<SourceLocation> getLocations() { return null; }` |
| 신규 메소드 | — | `@Override public ErrorClassification getErrorType() { return ErrorType.DataFetchingException; }` |
| `@Override` 추가 | — | `getMessage()`, `getExtensions()` 에 명시 |
| Javadoc | 기존 | graphql-java 14.0 deprecation 컨텍스트 추가, 예시 JSON 형식 명시 |

**파일 2**: `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/CmGraphQlMsgXssException.java`

| 변경 | Before | After |
|---|---|---|
| 파일 존재 | ✅ | ❌ (삭제) |
| 사용처 | 0건 (grep으로 확인) | — |
| `toSpecification()` deprecated 호출 | 존재 | 제거 (함께 사라짐) |

### 1.2 보강 단위 테스트

**파일**: `now-cm/now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/CmGraphQLExceptionTest.java` (4 케이스 추가)

| TC | 검증 내용 |
|---|---|
| H-4-1: `shouldImplementGraphQLError` | `gqe instanceof GraphQLError` → true |
| H-4-2: `getErrorType_shouldReturnDataFetchingException` | `getErrorType()` returns `ErrorType.DataFetchingException` (non-null ErrorClassification) |
| H-4-3: `getExtensions_shouldReturnMapWithCmExceptionKeys` | `getExtensions()` returns map with `success`, `error` keys (CmException 기반) |
| H-4-4: `getLocations_shouldReturnNull` | `getLocations()` returns null or empty list (GraphQLError 계약 허용) |

## 2. 검증 결과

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
| 전체 테스트 | 14 (CmGraphQLExceptionTest 9 + AbstractDataFetcherExceptionResolverTest 5) |
| 성공 | 14 |
| 실패 | 0 |
| 스킵 | 0 |
| 소요 | 0.371s |

### 2.3 Spotless

```bash
$ ./gradlew :now-cm:now-cm-graphql:spotlessJavaCheck
BUILD SUCCESSFUL
```

### 2.4 영향 컨슈머 모듈 빌드

| 모듈 | 결과 |
|---|---|
| `now-am:now-am-webmvc-server` | ✅ SUCCESS |
| `now-flm:now-flm-webmvc-server` | ✅ SUCCESS |
| `now-hr:now-hr-webmvc-server` | ✅ SUCCESS |
| `now-ct:now-ct-webmvc-server` | ✅ SUCCESS |
| `now-login:now-login-webmvc-server` | ✅ SUCCESS |
| `now-share:now-share-webmvc-server` | ✅ SUCCESS |
| `now-sync:now-sync-webmvc-server` | ✅ SUCCESS |

7/7 SUCCESS. 시그니처 변경 없음 (`RuntimeException`은 `GraphQLException`의 상위 호환, 호출부 영향 없음).

### 2.5 `CmGraphQlMsgXssException` 삭제 확인

```bash
$ find /Users/nowone/nowworks/now-msa -name "CmGraphQlMsgXssException.java"
(empty)  # 소스 파일 없음
```

```bash
$ git status
 D now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/CmGraphQlMsgXssException.java
```

git 트리에서 삭제됨.

## 3. 회귀 검증

| 항목 | 결과 |
|---|---|
| 기존 10건 테스트 | 10/10 SUCCESS |
| 신규 4건 테스트 | 4/4 SUCCESS |
| 7+ 컨슈머 모듈 `build` | 7/7 SUCCESS |
| 응답 스키마 (`extensions` keys) | 100% 호환 (테스트로 명시) |

## 4. 특이사항

1. **`super(e)` 호출 호환성**: `GraphQLException(Throwable)`은 `RuntimeException(Throwable cause)`로 위임. 본 PR에서 `super(e)` 호출은 변경 없으며, `RuntimeException`에서도 동일 시그니처�� 받아 호환됨.

2. **`getLocations()` null 반환**: GraphQLError 인터페이스 계약상 null 또는 empty list 모두 허용. 본 구현은 null 반환 (도메인 예외 래퍼이므로 GraphQL 문서 위치 정보 없음).

3. **`getErrorType()` 명시**: graphql-java 기본은 `null` 반환이지만, 본 구현은 `ErrorType.DataFetchingException` 반환. 클라이언트/디버깅에서 오류 분류가 가능해짐.

4. **컨슈머 영향 없음**: `GraphQLException`을 명시적으로 catch하거나 throws하는 코드는 grep 결과 없음. `RuntimeException`이 `GraphQLException`의 상위 호환이므로 안전.

5. **`AbstractDataFetcherExceptionResolver` 분기 의미 보존**: `ex instanceof GraphQLError ge` 분기에서 CmGraphQLException도 GraphQLError이지만, `ex instanceof CmGraphQLException` 분기�� 먼저 체크되므로 행동 보존.

6. **`CmGraphQlMsgXssException` 삭제 안전성**: 사전 grep으로 사용처 0건 확인. dead code로 즉시 삭제.

## 5. 다음 단계

- **Stage 2**: 최종 보고서 작성 + todo 갱신. **마지막 커밋 직전** 작업지시자 승인 요청.

## 6. 커밋

| 항목 | 값 |
|---|---|
| 커밋 해시 | (Stage 1 종료 시점에 기재) |
| 커밋 메시지 | `[task_m100_63 stage1] graphql-java Deprecated API 제거` |
| 변경 파일 | 3 (소스 1, 테스트 1, 삭제 1) |
