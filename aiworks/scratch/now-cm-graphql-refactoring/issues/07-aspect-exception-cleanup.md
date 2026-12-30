# Aspect / log 정리 (M-2 + M-3 + M-4)

Status: needs-triage

## Parent

`aiworks/scratch/now-cm-graphql-refactoring/PRD.md`

## What to build

`GqlSchemaMappingAspect`와 `AbstractDataFetcherExceptionResolver`의 잡일을 정리한다.

1. **M-2** `AbstractDataFetcherExceptionResolver#log()` 4중 오버로드를 1~2개로 축소
2. **M-3** `GqlSchemaMappingAspect#aroundSchemaMapping`의 `throws Throwable`을 도메인 예외 래핑으로 제거
3. **M-4** `GqlSchemaMappingAspect` 내 죽은 코드(사용되지 않는 주석 블록 `findDataFetchingEnvironment`, `toDotPath`) 제거

## 변경 대상

- `com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolver`
  - `log(Throwable e)`, `log(Throwable e, String prefix)` 2개로 정리
  - `log(CmException ...)` 오버로드 제거
- `com.nowone.cm.graphql.controller.GqlSchemaMappingAspect`
  - `public Object aroundSchemaMapping(ProceedingJoinPoint jp)` (throws 제거)
  - `try { ... } catch (CmException e) { throw new CmGraphQLException(e); } catch (Throwable t) { throw new CmGraphQLException(new CmException(COMMON_ERROR, t)); }`
  - L80-89, L94-124 주석 블록 제거

## Acceptance criteria

- [ ] `log(CmException ...)` 오버로드 0개 (grep)
- [ ] `log` 메소드 시그니처 2개 이하
- [ ] `aroundSchemaMapping` 시그니처에 `throws Throwable` 없음
- [ ] 모든 catch 블록이 `CmException` → `CmGraphQLException` 래핑
- [ ] `findDataFetchingEnvironment`, `toDotPath` 주석 블록 제거 (grep)
- [ ] `GqlSchemaMappingAspectTest` 통과
- [ ] 로그 포맷(키/prefix) 100% 호환

## 의존성

- 없음

## Blocked by

- None

## Blocked (후속 작업)

- 없음

## 참고

- 분석 보고서: `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §3 M-2, M-3, M-4

## Comments
