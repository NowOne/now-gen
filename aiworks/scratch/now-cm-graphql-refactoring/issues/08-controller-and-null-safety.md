# Controller / 메시지 / null-safety 정리 (M-6 + M-7 + L-2 + L-6 + L-7)

Status: needs-triage

## Parent

`aiworks/scratch/now-cm-graphql-refactoring/PRD.md`

## What to build

`RootGqlController`, `CmGraphQLException`, `GqlBatchLoadHelper`의 사소한 결함을 일괄 정리한다.

1. **M-6** `RootGqlController.alive()` (`@MutationMapping`)는 부수효과가 없으므로 제거. `isAlive()`만 유지.
2. **M-7** `CmGraphQLException.getExtensionsMap()`이 항상 `new HashMap<>()`로 시작. `Map.of` / `LinkedHashMap` 지연 빌드 + 필요 시에만 할당.
3. **L-2** `getExtensions()` / `getExtensionsMap()` 책임 중복 정리. `getExtensionsMap()`은 "message"를 넣지 않고, 호출자(`AbstractDataFetcherExceptionResolver.getGraphQLError`)가 다국어 메시지 key를 단독으로 put.
4. **L-6** `GqlSchemaMappingAspect`의 `targetClass.getAnnotation(SchemaMapping.class)`를 `AnnotationUtils.findAnnotation(target, SchemaMapping.class)`로 변경 (이슈 03과 중복 작업 가능 → 통합 진행)
5. **L-7** `GqlSchemaMappingAspect.aroundSchemaMapping`, `GqlBatchLoadHelper.loadChildList`의 매개변수에 `@NonNull` 명시

## 변경 대상

- `com.nowone.cm.graphql.controller.RootGqlController`
  - `@MutationMapping alive()` 제거
  - `@QueryMapping isAlive()`에 `description` 명시
- `com.nowone.cm.graphql.exception.CmGraphQLException`
  - `getExtensionsMap()`에서 `message` 키 put 제거
  - `LinkedHashMap` 지연 빌드
- `com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolver#getGraphQLError()`
  - `message` 키 put 책임을 여기로 명시적으로 이동
- `com.nowone.cm.graphql.controller.GqlSchemaMappingAspect`
  - `AnnotationUtils.findAnnotation` 적용
  - `aroundSchemaMapping(ProceedingJoinPoint jp, ...)` 매개변수 `@NonNull`
- `com.nowone.cm.graphql.controller.GqlBatchLoadHelper`
  - `loadChildList(...)` 7개 매개변수 모두 `@NonNull` 명시
  - `parents` 가 `Set`이므로 null 방어 1줄 (현재는 부모 null/empty 분기 존재)

## Acceptance criteria

- [ ] `RootGqlController`에 `@MutationMapping` 0개 (grep)
- [ ] `getExtensionsMap()`이 `CmException`이 아닌 경우 `Map.of("success", false)` 반환
- [ ] `message` 키는 오직 `AbstractDataFetcherExceptionResolver.getGraphQLError`에서만 put
- [ ] `AnnotationUtils.findAnnotation` 사용으로 추상 베이스 클래스 상속 시에도 typeName 인식
- [ ] `@NonNull` / `@Nullable` 명시 비율 80% 이상 (7개 매개변수 중 7개 모두 @NonNull)
- [ ] 모든 기존 테스트 통과
- [ ] 응답 호환성 100%

## 의존성

- 권장: 이슈 01, 02, 03, 04 완료 후. (다만 L-6은 이슈 03과 중복이므로 통합 진행 가능)

## Blocked by

- 권장: 이슈 01, 02, 04 (예외/Resolver 구조 안정화 후)
- 통합 가능: 이슈 03 (L-6)

## 참고

- 분석 보고서: `aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md` §3 M-6, M-7, §4 L-2, L-6, L-7
- `org.springframework.lang.NonNull` (Spring 제공) 또는 `jakarta.annotation.Nonnull` 중 컨벤션 확인

## Comments
