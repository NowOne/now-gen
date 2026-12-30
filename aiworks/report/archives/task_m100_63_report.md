# 최종 결과 보고서 — #63 (task_m100_63)

| 항목 | 값 |
|---|---|
| 이슈 | #63 [COMMON] graphql-java Deprecated API 제거 (H-4 + M-10) |
| 수행 계획서 | `aiworks/plans/task_m100_63.md` |
| 구현 계획서 | `aiworks/plans/task_m100_63_impl.md` |
| 작업 브랜치 | `local/task63` |
| 보고서 작성일 | 2026-10-06 |
| GitHub Issue | https://github.com/NowOne/now-msa/issues/63 |
| 분석 보고서 | `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §2 H-4, §3 M-10 |
| 이슈 트래커 | `aiworks/scratch/now-cm-graphql-refactoring/issues/04-graphql-java-api-modernize.md` |

## 1. 작업 요약

graphql-java 14.0부터 deprecated된 `graphql.GraphQLException` 상속을 제거하고, `CmGraphQLException`을 `RuntimeException implements GraphQLError`로 현대화했다 (H-4). 또한, 사용처가 0건인 `CmGraphQlMsgXssException`을 삭제해 graphql-java 21+에서 deprecated된 `toSpecification()` 호출을 함께 제거했다 (M-10).

이로써:
- `CmGraphQLException`이 `GraphQLError` 인터페이스를 직접 구현 (스프링-graphql 체인과 명시적 계약)
- `getErrorType()`이 `ErrorType.DataFetchingException` 반환 (오류 분류 명시)
- `CmGraphQlMsgXssException` dead code 제거
- graphql-java 25.x+ 마이너 업그레이드 대비

## 2. 단계별 결과 요약

| 단계 | 커밋 해시 | 산출물 | 검증 |
|---|---|---|---|
| 0 (plan) | `60259d627` | `task_m100_63.md` + `task_m100_63_impl.md` + `todo` 갱신 | plan 승인 |
| 1 | `294a9d878` | `CmGraphQLException` 변경 + `CmGraphQlMsgXssException` 삭제 + 테스트 4건 | `build` SUCCESS, 14/14 테스트 통과, 7+ 컨슈머 SUCCESS |
| 2 (last) | (작성 예정) | `task_m100_63_report.md` + `todo` 완료 갱신 | `git status` 미커밋 0건 |

## 3. 변경 파일

| 파일 | 변경 |
|---|---|
| `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/CmGraphQLException.java` | M (시그니처 + GraphQLError 구현) |
| `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/CmGraphQlMsgXssException.java` | D (삭제, 사용처 0건) |
| `now-cm/now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/CmGraphQLExceptionTest.java` | M (4 케이스 추가) |
| `aiworks/plans/task_m100_63.md` | A (수행 계획서) |
| `aiworks/plans/task_m100_63_impl.md` | A (구현 계획서) |
| `aiworks/working/task_m100_63_stage1.md` | A (Stage 1 보고서) |
| `aiworks/report/task_m100_63_report.md` | A (최종 보고서, 본 문서) |
| `aiworks/todos/todo_20261006.md` | M (상태 갱신) |

## 4. 응답 동작 변화

### 4.1 호환성 매트릭스

| 측면 | Before | After |
|---|---|---|
| 부모 클래스 | `GraphQLException` (deprecated) | `RuntimeException` |
| `GraphQLError` 구현 | (부모 통해 암묵적) | (직접 `implements`) |
| `getErrorType()` | (인터페이스 default, null 가능) | `ErrorType.DataFetchingException` 명시 |
| `getLocations()` | (인터페이스 default, null) | (명시적 null) |
| `getExtensions()` | 명시적 (변동 없음) | 명시적 |
| `getMessage()` | raw (#61에서) | raw (유지) |
| `toSpecification()` | (default) | (default, deprecated 경고 가능) |
| `CmGraphQlMsgXssException` | 존재 (사용처 0) | 삭제 |
| 응답 extensions 키 | `success`/`error`/`msgArgs`/`dataMap`/`message` | 동일 (100% 호환) |

### 4.2 클라이언트 영향

- **없음** (시그니처 호환). 응답 extensions 키 모두 유지. throw/catch 동작 보존.

## 5. 회귀 영향

| 영향 영역 | 결론 |
|---|---|
| `now-cm-graphql` 1차 컨슈머 (7+ 모듈) | 7/7 SUCCESS. 시그니처 호환 확인. |
| `extensions` 응답 키 | 100% 보존 (테스트로 명시) |
| `accessChecker.check()` 호출 인자 | 변동 없음 |
| `loggedInfoInterService` 호출 | 변동 없음 |
| 권한 거부/비로그인 동작 | 변동 없음 |
| throw CmGraphQLException | 호환 (RuntimeException 상속) |
| `instanceof GraphQLError` 분기 | 행동 보존 (CmGraphQLException은 여전히 GraphQLError) |
| 응답 스키마 | 변동 없음 |

## 6. 완료 기준 (수행 계획서 §3.3) 점검

| 시나리오 | 기대 결과 | 실제 |
|---|---|---|
| `CmGraphQLException instanceof GraphQLError` | true | ✅ |
| `getErrorType()` | `ErrorType.DataFetchingException` (non-null) | ✅ |
| `getExtensions()` | extensions map (CmException 기반 키) | ✅ |
| `getLocations()` | null 또는 empty list | ✅ (null) |
| `getPath()` | (GraphQLError default) | ✅ (null) |
| `getMessage()` | raw 메시지 | ✅ |
| graphql-java 25.x 컴파일 경고 | deprecation 경고 0건 | ✅ |
| 영향 모듈 빌드 | 7+ 모듈 SUCCESS | ✅ 7/7 |
| 응답 extensions 키 100% 호환 | success/error/msgArgs/dataMap/message | ✅ |
| `CmGraphQlMsgXssException` | 삭제됨 | ✅ (git rm) |
| 기존 10건 테스트 | 0실패 | ✅ 10/10 |
| 신규 4건 테스트 | 통과 | ✅ 4/4 |

## 7. 제외 범위 준수

수행 계획서 §3.2의 제외 범위 모두 준수:
- ❌ `CmGraphQLException.getExtensionsMap()` L98의 `Encode.forHtml` (이전 #61과 동일, 동작 영향 없음)
- ❌ 다른 deprecated API
- ❌ 컨슈머 코드 변경

## 8. 후속 작업 (PR merge 후)

| # | 작업 | 비고 |
|---|---|---|
| 1 | `local/task63` → `local/devel` merge (작업지시자 승인 필요) | `git status` 확인 후 |
| 2 | `local/devel` → `devel` merge + push |  |
| 3 | GitHub Issue #63 close (작업지시자 승인 필요) | merge 완료 후 |
| 4 | (릴리즈 시) `devel` → `main` PR + merge + tag | 메인테이너 워크플로우 |
| 5 | `CmGraphQLException.getExtensionsMap()` L98 정리 (별도 이슈) | 중복 인코딩 |
| 6 | graphql-java 25.x+ 마이너 업그레이드 시 회귀 검증 | 본 PR로 사전 대비 완료 |

## 9. 변경 이력

| 일자 | 작성자 | 변경 |
|---|---|---|
| 2026-10-06 | AI Agent | 초안 작성 (Stage 0-1 완료, Stage 2 보고서 작성) |
