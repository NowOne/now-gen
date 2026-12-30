# #142 Stage 2 — 배치 로더 요청 컨텍스트 전파 교정

- 마일스톤: `m100` (`V1.0.0`) · 작업 브랜치: `local/task142` · Stage 1 커밋: `3dedd07a9`
- 승인: 구현계획서 v1의 Stage 2 사전 일괄 승인. 기준선과 같은 기존 실패 7건은 회귀로 보지 않는다.

## 변경 사항

- `GqlBatchLoadHelper.java`: `loadChildList()` 호출 시 `CmScopedHelper.ctx()`를 캡처하고, 워커의 자식 조회 구간에만 `ScopedValue.where(CmScopedHelper.CTX, requestContext)`로 동일 인스턴스를 재바인딩한다. 요청 컨텍스트가 없으면 생성하지 않고 이전처럼 조회한다. 공개 시그니처, `Schedulers.boundedElastic()` 및 청크 분할은 그대로다.
- `GqlBatchLoadHelperTest.java`: 호출 때만 컨텍스트를 바인딩하고 스코프 밖에서 구독해, 목 서비스의 워커 스레드가 호출 스레드와 다르면서 원본 인스턴스를 관측하는지 검증했다. 미바인딩 조회가 컨텍스트를 생성하지 않고 같은 결과를 반환하는 테스트도 추가했다. 기존 테스트 9건은 수정하지 않았다.
- Java 구현과 테스트에는 설치된 `java-coding-standards`를 적용했다.

## 검증

| 명령 | 종료 코드 | 결과 |
| --- | ---: | --- |
| `./gradlew :now-cm:now-cm-graphql-controller:test --offline --console=plain --no-daemon --rerun-tasks --tests '*GqlBatchLoadHelperTest*'` | 0 | 신규 2건과 기존 9건 모두 통과 |
| `./gradlew :now-cm:now-cm-graphql-controller:test --offline --console=plain --no-daemon --rerun-tasks` | 1 | 기존 기준선과 동일한 7건만 실패 |
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | 0 | 빌드 성공, 테스트 태스크는 `UP-TO-DATE` |
| `./gradlew :now-cm:now-cm-graphql-controller:build --offline --console=plain --no-daemon` | 1 | `spotlessJavaCheck` 통과, 테스트는 기존 기준선과 동일한 7건만 실패 |

| JUnit XML 범위 | 테스트 | 실패 | 오류 | 건너뜀 |
| --- | ---: | ---: | ---: | ---: |
| `now-cm-cmm` 최초 기준선 (Stage 1 전) | 68 | 0 | 0 | 0 |
| `now-cm-cmm` Stage 2 전 (Stage 1 후) | 74 | 0 | 0 | 0 |
| `now-cm-cmm` Stage 2 후 | 74 | 0 | 0 | 0 |
| `now-cm-graphql-controller` Stage 2 전 | 19 | 7 | 0 | 0 |
| `now-cm-graphql-controller` Stage 2 후 (`test` / `build` 동일) | 21 | 7 | 0 | 0 |
| `GqlBatchLoadHelperTest` Stage 2 후 (대상 테스트만 실행) | 11 | 0 | 0 | 0 |

GraphQL 모듈의 실패는 모두 `GqlSchemaMappingAspectTest`의 Mockito `UnnecessaryStubbingException`이다. [Stage 1 보고서](task_m100_142_stage1.md)에 기록한 기준 커밋 `1a5691d67`의 기존 실패 7건과 테스트 ID 및 예외 유형이 모두 동일하다. 신규 실패와 기준선 초과 실패는 각각 0건이다.

- `aroundSchemaMapping_shouldBuildPathFromClassAndMethodAnnotations`
- `aroundSchemaMapping_shouldCacheAndReusePath_acrossManyInvocations`
- `aroundSchemaMapping_shouldFallbackToClassAndMethodNames_whenAnnotationsAreMissing`
- `aroundSchemaMapping_shouldProceedAndReturnResult_whenAccessAllowed`
- `aroundSchemaMapping_shouldThrowCmGraphQLException_whenAccessDenied`
- `aroundSchemaMapping_shouldUseInterfaceSchemaMapping_whenImplHasNoAnnotation`
- `aroundSchemaMapping_shouldUseSuperclassSchemaMapping_whenChildHasNoAnnotation`

GenTest, `spotlessApply`, Graphify 및 멀티스키마 검증은 실행하지 않았다. Graphify와 통합 검증은 Stage 3 범위이며, 최종 승인·통합·Issue 종료는 별도다.
