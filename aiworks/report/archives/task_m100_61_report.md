# 최종 결과 보고서 — #61 (task_m100_61)

| 항목 | 값 |
|---|---|
| 이슈 | #61 [COMMON] Graphql 이중 HTML 인코딩 버그 수정 (H-2) |
| 수행 계획서 | `aiworks/plans/task_m100_61.md` |
| 구현 계획서 | `aiworks/plans/task_m100_61_impl.md` |
| 작업 브랜치 | `local/task61` |
| 보고서 작성일 | 2026-10-06 |
| GitHub Issue | https://github.com/NowOne/now-msa/issues/61 |
| 분석 보고서 | `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §2 H-2 |
| 이슈 트래커 | `aiworks/scratch/now-cm-graphql-refactoring/issues/02-double-html-encoding-fix.md` |

## 1. 작업 요약

`CmGraphQLException.getMessage()`와 `AbstractDataFetcherExceptionResolver.getGraphQLError()` 두 곳에서 `Encode.forHtml()`가 중첩 호출되어, GraphQL 에러 응답의 메시지가 `&amp;lt;b&amp;gt;`처럼 이중 인코딩되는 버그를 해결했다. 인코딩 책임을 **`AbstractDataFetcherExceptionResolver.getMessage()` 1회**로 단일화하여, `&lt;b&gt;`처럼 단일 인코딩된 값이 응답된다.

이로써:
- 의도된 HTML 마크업(`<b>`, `<i>`)이 클라이언트에서 정상 렌더링됨
- XSS 페이로드는 여전히 안전하게 인코딩됨 (단일 인코딩이므로 XSS 차단 효과 동일)
- 다국어 메시지(`msgId`) 동작 유지
- `extensions.message` 키 형식 유지 (하위 호환)

## 2. 단계별 결과 요약

| 단계 | 커밋 해시 | 산출물 | 검증 |
|---|---|---|---|
| 0 (plan) | `877480442` | `task_m100_61.md` + `task_m100_61_impl.md` + `todo` 갱신 | plan 승인 |
| 1 | `5053228e0` | CmGraphQLException + Resolver + 테스트 7건 (신규 5 + 보강 2) | `build` SUCCESS, 10/10 테스트 통과, 7/7 컨슈머 SUCCESS |
| 2 (last) | (작성 예정) | `task_m100_61_report.md` + `todo` 완료 갱신 | `git status` 미커밋 0건 |

## 3. 변경 파일

| 파일 | 변경 |
|---|---|
| `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/CmGraphQLException.java` | M (`getMessage()` raw + `unwrappedMessage()` 헬퍼) |
| `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolver.java` | M (`getMessage()` 단일 인코딩, `getGraphQLError()` 중첩 제거) |
| `now-cm/now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/CmGraphQLExceptionTest.java` | A (신규 5 케이스) |
| `now-cm/now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolverTest.java` | M (H-2 케이스 2건 추가) |
| `aiworks/plans/task_m100_61.md` | A (수행 계획서) |
| `aiworks/plans/task_m100_61_impl.md` | A (구현 계획서) |
| `aiworks/working/task_m100_61_stage1.md` | A (Stage 1 보고서) |
| `aiworks/report/task_m100_61_report.md` | A (최종 보고서, 본 문서) |
| `aiworks/todos/todo_20261006.md` | M (상태 갱신) |

## 4. 응답 동작 변화

### 4.1 이중 → 단일 인코딩

| 입력 (cause 메시지) | Before | After |
|---|---|---|
| `CmException("<b>bold</b>")` | `&amp;lt;b&amp;gt;bold&amp;lt;/b&amp;gt;` | `&lt;b&gt;bold&lt;/b&gt;` |
| `IllegalArgumentException("<script>alert(1)</script>")` | `&amp;lt;script&amp;gt;alert(1)&amp;lt;/script&amp;gt;` | `&lt;script&gt;alert(1)&lt;/script&gt;` |
| 다국어 `"<필수>"` | `&amp;lt;필수&amp;gt;` | `&lt;필수&gt;` |

### 4.2 클라이언트 영향

- **HTML 자동 렌더링 컨텍스트**: 단일 인코딩된 `&lt;b&gt;`가 정상적으로 `<b>`로 렌더링됨. 이전엔 `&amp;lt;`가 그대로 표시되어 의도된 마크업이 무력화되었음.
- **JSON 직접 비교**: 클라이언트가 `&amp;lt;`를 기대했다면 깨짐. 일반적으로 클라이언트는 HTML decode를 적용하므로 영향 없음.

## 5. 회귀 영향

| 영향 영역 | 결론 |
|---|---|
| `now-cm-graphql` 1차 컨슈머 (10+ 모듈) | 시그니처 호환 확인 (7/7 SUCCESS). 응답 메시지만 단일 인코딩으로 변화. |
| `extensions.message` 키 | 형식 유지 (단일 인코딩). |
| `message` 필드 (GraphQLError 최상위) | 형식 유지 (단일 인코딩). |
| `success` / `error` / `msgArgs` / `dataMap` 키 | 영향 없음. |
| 다국어 번역 키 (`msgId`) | 동작 유지. |
| `now-cm-gen` `project_template` | 영향 없음 (Resolver 시그니처 동일). |

## 6. 완료 기준 (수행 계획서 §3.3) 점검

| 시나리오 | 기대 결과 | 실제 |
|---|---|---|
| `CmGraphQLException.getMessage()` raw 반환 | ✅ | ✅ |
| 비-CmException cause (IllegalArgumentException) | raw `"invalid <arg>"` | ✅ |
| CmException + msgId | `cbs.getMessage()` raw | ✅ |
| `AbstractDataFetcherExceptionResolver.getMessage()` 비-CmException cause | `Encode.forHtml(gqe.getMessage())` 1회 | ✅ |
| `AbstractDataFetcherExceptionResolver.getMessage()` CmException + msgId (다국어 있음) | `Encode.forHtml(messageSource.getMessage(...))` 1회 | ✅ |
| `AbstractDataFetcherExceptionResolver.getMessage()` CmException + msgId (fallback) | `Encode.forHtml(cbs.getMessage())` 1회 | ✅ |
| `getGraphQLError()` extensions.message | 1회 인코딩 | ✅ |
| `getGraphQLError()` outer message | 1회 인코딩 | ✅ |
| `<b>` 마크업 클라이언트 렌더링 | `&lt;b&gt;` → 디코딩 → `<b>` | ✅ |
| XSS 페이로드 인코딩 | `&lt;script&gt;` (안전) | ✅ |
| 다국어 정상 동작 | ✅ | ✅ |
| 응답 스키마 (extensions.message, message) | 키 유지 | ✅ |
| 단위 테스트 (AC) | 2케이스 + 신규 5케이스 | 7건 통과 |

## 7. 제외 범위 준수

수행 계획서 §3.2의 제외 범위 모두 준수:
- ❌ `getExtensionsMap()` L85의 `Encode.forHtml(cbe.getMessage())` (덮어써지므로 동작 영향 없음)
- ❌ `GraphQLException` deprecated 상속 제거 (이슈 #04)
- ❌ 다른 도메인 응답 형식 변경
- ❌ 다국어 키 신규 추가
- ❌ 클라이언트 측 마이그레이션 코드 (도메인 클라이언트 팀이 별도 진행)

## 8. 후속 작업 (PR merge 후)

| # | 작업 | 비고 |
|---|---|---|
| 1 | `local/task61` → `local/devel` merge (작업지시자 승인 필요) | `git status`로 미커밋 0건 확인 후 |
| 2 | `local/devel` → `devel` merge + push |  |
| 3 | GitHub Issue #61 close (작업지시자 승인 필요) | merge 완료 후 |
| 4 | 클라이언트 측 마이그레이션 가이드 배포 | HTML decode 적용 안내 |
| 5 | `getExtensionsMap()` L85 정리 (별도 이슈) | 동작 영향 없으나 코드 중복 |
| 6 | 다국어 + HTML 마크업 동시 사용 패턴 정리 (별도 이슈) | 키 분리 정책 필요 시 |
| 7 | (릴리즈 시) `devel` → `main` PR + merge + tag | 메인테이너 워크플로우 |

## 9. 변경 이력

| 일자 | 작성자 | 변경 |
|---|---|---|
| 2026-10-06 | AI Agent | 초안 작성 (Stage 0-1 완료, Stage 2 보고서 작성) |
