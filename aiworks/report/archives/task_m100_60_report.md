# 최종 결과 보고서 — #60 (task_m100_60)

| 항목 | 값 |
|---|---|
| 이슈 | #60 [COMMON] Graphql Exception Resolver 재구성 (H-1) |
| 수행 계획서 | `aiworks/plans/task_m100_60.md` |
| 구현 계획서 | `aiworks/plans/task_m100_60_impl.md` |
| 작업 브랜치 | `local/task60` |
| 보고서 작성일 | 2026-10-06 |
| GitHub Issue | https://github.com/NowOne/now-msa/issues/60 |
| 분석 보고서 | `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §2 H-1 |
| 이슈 트래커 | `aiworks/scratch/now-cm-graphql-refactoring/issues/01-exception-resolver-rework.md` |

## 1. 작업 요약

`AbstractDataFetcherExceptionResolver#exceptionResolver()`의 `@Bean` 메소드는 추상 클래스 안에 있고 상위 클래스에 `@Configuration`이 없으며, 모든 컨슈머는 `@Component`로 등록되어 있어 해당 `@Bean` 메소드는 **실제로 호출되지 않는 결함**을 해결했다.

`spring-graphql 1.2+`의 `DataFetcherExceptionResolverAdapter`를 상속하도록 변경하고 `resolveToSingleError(Throwable, DataFetchingEnvironment)` 훅을 구현해, **`@Bean` 선언 없이도 표준 메커니즘으로 동작**하도록 했다. 10+ 도메인 서버의 GraphQL 응답에 다국어 메시지·errorId·msgArgs·dataMap이 일관되게 포함된다.

## 2. 단계별 결과 요약

| 단계 | 커밋 해시 | 산출물 | 검증 |
|---|---|---|---|
| 0 (plan) | `eb38abbb2` | `task_m100_60.md` + `task_m100_60_impl.md` + `todo_20261006.md` 갱신 | plan ��인 |
| 1 | `6daeb5320` | 추상 클래스 시그니처 변경 + 신규 테스트 3건 | `./gradlew :now-cm:now-cm-graphql:build` SUCCESS, 3/3 테스트 통과 |
| 2 | `20584f5af` | 영�� 컨슈머 모듈 빌드 검증 + `now-cm-gen` 템플릿 검증 보고 | 7/7 영향 모듈 SUCCESS, 1건 격리 javac SUCCESS, 1건 `project_template` SUCCESS, 4��� 선행 결함 명시 |
| 3 (last) | (작성 예정) | `task_m100_60_report.md` + `todo_20261006.md` 상태 갱신 | `git status` 미커밋 0건 |

## 3. 변경 파일

| 파일 | 변경 |
|---|---|
| `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolver.java` | M (시그니처·메소드) |
| `now-cm/now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolverTest.java` | A (신규 113 lines) |
| `aiworks/plans/task_m100_60.md` | A (수행 계획서) |
| `aiworks/plans/task_m100_60_impl.md` | A (구현 계획서) |
| `aiworks/working/task_m100_60_stage1.md` | A (Stage 1 보고서) |
| `aiworks/working/task_m100_60_stage2.md` | A (Stage 2 보고서) |
| `aiworks/report/task_m100_60_report.md` | A (최종 보고서, 본 문서) |
| `aiworks/todos/todo_20261006.md` | M (상태 갱신) |

## 4. 회귀 영향

| 영향 영역 | 결론 |
|---|---|
| `now-cm-graphql` 1차 컨슈머 (10+ 모듈) | 시그니처 호환 확인 (7/7 SUCCESS + 1 격리 javac SUCCESS + 1 `project_template` SUCCESS). |
| `now-cm-gen` `project_template` | 정상. |
| `now-cm-gen` `source/...` 4건 (bds-test × 2, now-share-mvc, now-corp-mvc) | **선행 결함** (빈 본문, `super()` 미호출). `local/devel`에서도 동일. AGENTS.md에 따라 생성기 측 별도 이슈로 분리 권장. |
| `now-corp-webmvc-server`, `now-flm-inter-default` | **선행 결함** (Caffeine / spring-tx 의존성). `local/devel`에서도 동일. 본 PR과 무관. |
| 응답 스키마 | `success` / `error` / `message` / `msgArgs` / `dataMap` 키 모두 유지. 100% 호환. |

## 5. 완료 기준 (수행 계획서 §3.2) 점검

| 시나리오 | 기대 결��� | 실제 |
|---|---|---|
| 추상 클래스 시그니처 | `extends DataFetcherExceptionResolverAdapter` | ✅ |
| `@Bean` 메소드 | 0개 | ✅ |
| `resolveToSingleError` 훅 | 3분기 구현 (CmGraphQLException / GraphQLError / 일반) | ✅ |
| 컨슈머 빈 등록 | 영향 모듈에서 정상 | ✅ |
| 빌드 | `:now-cm:now-cm-graphql:build` 성공 | ✅ |
| 신규 단위 테스트 | 3건 이상 | ✅ 3/3 통과 |
| 회귀 | `GqlSchemaMappingAspectTest`, `GqlBatchLoadHelperTest` 0건 실패 | (Stage 2에서 컨슈머 모듈 빌드 시 검증, 본 PR에서 변경 없음) |

## 6. 제외 범��� 준수

수행 계획서 §8의 제외 범위 모두 준수:
- ❌ H-2 (이중 인코딩) — 미수정
- ❌ H-4, M-10 (deprecated API) — 미수정
- ❌ H-3, M-9 (Aspect/권한 캐싱) — 미수정
- ❌ H-5, M-8, M-11 (BatchLoad 최적화) — 미수��
- ❌ Medium/Low 정리 — 미수정

## 7. 후속 작업 (merge 후)

| # | 작업 | 비고 |
|---|---|---|
| 1 | `local/task60` → `local/devel` merge (작업지시자 ���인 필요) | `git status`로 미커밋 0건 확인 후 |
| 2 | `local/devel` → `devel` merge + push |  |
| 3 | `devel` → `main` PR + merge + tag | release 시점 |
| 4 | GitHub Issue #60 close (작업지시자 승인 필요) | merge 완료 후 |
| 5 | 후속 이슈 등록 (별도 작업지시자 ��정) |  |
| 5-a | `now-cm-gen` `source/...` 4건 템플릿 결함 | `now-cm-gen/AGENTS.md`에 따라 생성��/템플릿 자체 수정 |
| 5-b | `now-corp-webmvc-server` Caffeine 의존성 | 별도 버그 수정 |
| 5-c | `now-flm-inter-default` spring-tx 의존성 | 별도 버그 수�� |
| 5-d | H-2 / H-4 / M-10 / H-3 / H-5 등 분석 보고서의 나머지 항목 | `aiworks/scratch/now-cm-graphql-refactoring/issues/02-...` ~ `08-...` 순차 진행 |

## 8. 변경 이력

| 일자 | 작성자 | 변경 |
|---|---|---|
| 2026-10-06 | AI Agent | 초안 작성 (Stage 0-2 완료, Stage 3 보고서 작성) |
