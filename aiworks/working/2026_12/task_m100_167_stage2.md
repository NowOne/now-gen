# Stage 2 완료 — JPA `addAll` 커밋·롤백 검증

- **Issue / 마일스톤:** NowOne/now-msa #167 (상위 #165), V1.0.0 (`m100`)
- **브랜치 / 직전 Stage 커밋:** `local/task167` / `f8e2fafee`
- **실행일 / 분류:** 2026-12-04, HIGH / Full, `BUG_FIX`, `TEST`
- **승인 근거:** [수행계획서 v1](../../plans/2026_12/task_m100_167.md)의 Batch Stage 1~3, [구현계획서 v1](../../plans/2026_12/task_m100_167_impl.md) 및 해당 소스 범위 승인. Spotless 실패 이후 작업지시자 메시지 `승인`으로 지적된 AssertJ 줄바꿈 3곳 수정 및 Batch 재개 승인.

## 변경 사항

- `now-cm/now-cm-data-jpa/build.gradle`: 기존 BOM이 관리하는 Spring Boot Data JPA 스타터와 H2만 각각 `testImplementation`, `testRuntimeOnly`로 추가했다. 운영 의존성·버전은 그대로다.
- `AbstractJPAAdapterAddAllTest.java`: 기존 단건 회귀를 유지하고, 독립 H2 인메모리 DB의 단일 스키마와 중첩 테스트 엔티티를 추가했다. Spring `JpaTransactionManager`, `AnnotationTransactionAttributeSource`, `TransactionInterceptor`로 실제 어댑터의 공개 `addAll`을 프록시 호출했다. 단건 `add` 실행 중 트랜잭션 활성화와 공유 `EntityManager` 결합을 확인했다. 로컬 JAR 및 소스에서 사용 API를 확인하고 `java-coding-standards`의 명시적 타입과 테스트 규칙을 적용했다.
- 정상 호출 뒤 새 `EntityManager`에서 두 행을 확인했다. 실패 케이스는 101번째 항목의 예외 또는 `null` 거부 직전에 같은 트랜잭션의 JDBC 연결에서 이미 저장된 100행을 확인한다. 이 JDBC 조회는 JPQL 자동 `flush`를 유발하지 않는다. 두 케이스 모두 이후 새 `EntityManager`에서 0행을 확인했다. 호출자가 트랜잭션을 직접 열거나 수동 롤백하지 않았다.

## 검증 결과

| 명령 | 결과 |
|---|---|
| `./gradlew :now-cm:now-cm-data-jpa:test --dry-run` | 의존성 변경 전·후 및 재개 후 각각 0 |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest --dry-run` | 의존성 변경 전·후 및 재개 후 각각 0 |
| `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run` | 의존성 변경 전·후 및 재개 후 각각 0 |
| `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck` | 최초 1(AssertJ 체인 줄바꿈 3곳); 중단 후 별도 승인 범위만 수정하여 재실행 0 |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest` | 재개 후 0, 대상 10건 통과 |
| `./gradlew :now-cm:now-cm-data-jpa:test` | 재개 후 0, 모듈 전체 50건 통과 |
| `git diff --check` | 0 |

모든 dry-run에서 자산 재생성 및 `GenTest` 작업이 없었다. JUnit XML의 실패·오류·건너뜀은 모두 0건이다. 최종 모듈 XML의 테스트 ID를 Stage 1의 47건 및 대상 10건과 대조하고 신규 ID가 아래 3건뿐임을 확인했다.

| JUnit ID: `AbstractJPAAdapterAddAllTest$TransactionTests` | 검증 |
|---|---|
| `commitsRowsVisibleToFreshEntityManager()` | 정상 커밋 후 별도 조회 2행 |
| `rollsBackFirstChunkWhenAddFailsAfterFlush()` | 경계 `flush` 뒤 JDBC 100행 → 예외 → 별도 조회 0행 |
| `rollsBackFlushedRowsWhenNullElementIsRejected()` | 경계 `flush` 뒤 JDBC 100행 → 단건 `null` 거부 → 별도 조회 0행 |

임시 세션 경로 `task167-stage2.j1u2RI/`에 최초 검증 로그(`pre-*-dry.log`, `post-*-dry.log`, `spotless.log`)와 `stage1-module-xml/`을 보존했다. 재개 로그(`*-dry.log`, `spotless.log`, `targeted.log`, `module.log`) 및 대상/모듈 XML(`targeted-xml/`, `module-xml/`)은 `task167-stage2-resume.xTvdbq/`에 별도 보존했다. 작업 트리의 최종 XML은 `now-cm/now-cm-data-jpa/build/test-results/test/`에 있다.

## 한계 및 인계

H2의 로컬 `create-drop` 검증은 운영 DB 방언을 보증하지 않는다. 애플리케이션 서버, 운영 DB, 자산·소스 생성, 전체 저장소 테스트 및 원격 작업은 실행하지 않았다. Stage 3 및 Graphify 갱신은 미실행이며 상위 세션에 인계한다.
