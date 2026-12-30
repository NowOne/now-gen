# #142 Stage 1 — 요청 컨텍스트 계약 문서화와 단위 테스트

- 마일스톤: `m100` (`V1.0.0`) · 작업 브랜치: `local/task142` · 기준 커밋: `1a5691d67`
- 승인: 구현계획서 v1의 Stage 1~3 사전 일괄 승인. 상위 세션이 GraphQL 기존 실패의 기준선 확인 결과와 단계 진행 결정을 전달했다.

## 변경 사항

- `docs/architecture/multi-tenant.md`에 §9 요청 컨텍스트 계약을 추가하고 뒤 절을 §10–14로 재번호화했다. 컨텍스트의 스키마 변경 지점 및 제한, 스레드 경계에서 재바인딩해야 하는 이유, 기본 스키마 폴백, 미바인딩 시 `null` 반환과 무검사 역참조 위치 10곳을 기록했다.
- `CmRequestContextTest.java`에 스키마 초기값과 변경 규칙, 요청 식별자, 이벤트 등록 순서, 바인딩 유무에 따른 헬퍼 동작을 검증하는 JUnit 테스트 6개를 추가했다. `getEvents()`는 없으므로 공개 `events` 필드로 등록 순서를 검증했다. 기존 `CmScopeContextTest`와 제품 소스는 변경하지 않았다.
- Java 테스트 작성에는 설치된 `java-coding-standards`를 적용했다.

## 검증

| 명령 | 종료 코드 | 결과 |
| --- | ---: | --- |
| `./gradlew :now-cm:now-cm-cmm:build --dry-run --offline --console=plain --no-daemon` | 0 | 태스크 목록에 GenTest 또는 생성 작업 없음 |
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | 0 / 0 | 추가 전과 추가 후 모두 빌드 및 `spotlessJavaCheck` 통과 |
| `./gradlew :now-cm:now-cm-graphql-controller:build --offline --console=plain --no-daemon` | 1 | 기존 `GqlSchemaMappingAspectTest` 7건만 실패. `GqlBatchLoadHelperTest` 9건 통과 |

| 모듈 및 시점 | 테스트 | 실패 | 오류 | 건너뜀 |
| --- | ---: | ---: | ---: | ---: |
| `now-cm-cmm` 추가 전 | 68 | 0 | 0 | 0 |
| `now-cm-cmm` 추가 후 | 74 | 0 | 0 | 0 |
| `now-cm-graphql-controller` Stage 1 | 19 | 7 | 0 | 0 |

상위 세션은 Stage 1 변경을 모두 `stash`한 뒤 기준 커밋 `1a5691d67` 상태에서 같은 GraphQL 빌드 명령을 독립 실행했다. 동일하게 `19 tests completed, 7 failed`가 출력됐고, 7건 모두 `GqlSchemaMappingAspectTest`의 Mockito `UnnecessaryStubbingException`이었다. `GqlBatchLoadHelperTest` 9건은 기준 커밋에서도 통과했다. 따라서 이 실패 7건은 기존 기준선이며 회귀로 집계하지 않는다. 신규 실패 및 기준선 초과 실패는 각각 0건이다.

GenTest, `spotlessApply`, Graphify 및 멀티스키마 검증은 실행하지 않았다. 승인된 Batch 범위에 따라 Stage 2로 진행하며 최종 승인은 별도다.
