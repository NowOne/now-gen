# Stage 1 완료 — JPA `addAll` 단건 계약 회귀

- **Issue / 마일스톤:** NowOne/now-msa #167 (상위 #165), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task167` / `46f0838d9`
- **실행일 / 분류:** 2026-12-04, HIGH / Full, `BUG_FIX`, `TEST`
- **승인 근거:** [수행계획서 v1](../../plans/2026_12/task_m100_167.md) §2 및 Stage 1~3 사전 일괄 승인 메시지 `수행계획서 v1을 Batch 모드로 승인`. [구현계획서 v1](../../plans/2026_12/task_m100_167_impl.md) 및 해당 소스 범위 별도 승인 메시지 `승인`(2026-12-04).

## 변경 사항

- `AbstractJPAAdapter.java`: `addAll`의 직접 `persist`를 가상 `add` 호출로 교체했다. 기존 `@Transactional`, `null`·빈 목록 무동작, 100건 경계와 반복문 종료 후의 `flush`/`clear`는 유지했다. 단건 감사 정책과 공개 API는 수정하지 않았다.
- `AbstractJPAAdapterAddAllTest.java`: 실제 상속 계층의 추상 `getJPARepository()`와 제네릭 `remove(D)`·`remove(ID)` 오버로드를 확인하고 중첩 픽스처를 구성했다. 단건 `add`와 `insert` 재정의, 초기화된 감사 시각 덮어쓰기, 잘못된 입력과 `null` 요소 거부, 무동작 목록, 99·100·101건에서 각각 1·2·2회의 `flush` 및 `clear`를 확인했다.
- 아키텍처·소스 생성 규칙·JPA 가이드·도메인 지도와 관련 CMS DBML의 감사 필드를 확인했다. 스키마 변경은 없다. 지도에서 작성 예정인 `now-cm/GLOSSARY.md`, `now-inter/GLOSSARY.md`는 작업 트리에 없었다. `java-coding-standards`의 명시적 타입, 생성자 주입 및 테스트 규칙을 적용했다.

## 검증 결과

| 순서 | 명령 | 종료 코드 / 결과 |
|---|---|---|
| 1 | `./gradlew :now-cm:now-cm-data-jpa:test --dry-run` | 0, 모듈 그래프 확인 |
| 2 | `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest --dry-run` | 0, 대상 테스트 그래프 확인 |
| 3 | `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run` | 0, Spotless 그래프 확인 |
| 4 | `./gradlew :now-cm:now-cm-data-jpa:test` | 0, 소스 수정 전 기준선 40건 통과 |
| 5 | `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0, 소스 수정 후 Palantir 포맷 통과 |
| 6 | `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest` | 0, 신규 대상 7건 통과 |
| 7 | `./gradlew :now-cm:now-cm-data-jpa:test` | 0, 모듈 전체 47건 통과 |
| 8 | `git diff --check` | 0, 공백 오류 없음 |

세 dry-run에 WebUI 자산 재생성 또는 `GenTest`를 실행하는 작업은 없었다. JUnit XML 기준 실패·오류·건너뜀은 모두 0건이다. 최종 모듈 XML의 클래스·테스트 ID를 기준선과 대상 실행의 합집합에 대조하여, `JpaCriteriaSupportTest` 36건, `OffsetLimitPageableTest` 4건, `AbstractJPAAdapterAddAllTest` 7건이 모두 포함됨을 확인했다.

대상 ID는 `delegatesToAddAndInsertOverridesAndOverwritesAuditTimes()`, `rejectsInvalidDtoUsingAddOverride()`, `rejectsNullElementUsingSingleAddContract()`, `ignoresNullAndEmptyListsWithoutSideEffects()`, `preservesFlushAndClearAtChunkBoundaries`의 99·100·101건 사례다. 대상 실행 XML은 최종 모듈 실행 전에 별도로 복사했다. 임시 세션 경로 `task167-stage1.MGyYFE/`에 `module-dry.log`, `target-dry.log`, `spotless-dry.log`, `baseline.log`, `spotless.log`, `targeted.log`, `module.log`, `baseline-xml/`, `targeted-xml/`을 보존했다. 최종 모듈 XML은 `now-cm/now-cm-data-jpa/build/test-results/test/`에 있다.

## 미실행 및 다음 단계

모의 `EntityManager` 검증은 실제 DB 커밋·롤백을 입증하지 않는다. Stage 2의 테스트 의존성 추가 및 H2 검증, Stage 3의 Graphify 갱신은 미실행이다. 전체 저장소 테스트, 소스·자산 생성, 포매터 CLI 및 `spotlessApply`, 원격 조작도 수행하지 않았다. Stage 1 커밋과 Batch 승인 조건 확인 후 상위 세션에 인계하며 Stage 2는 시작하지 않는다.
