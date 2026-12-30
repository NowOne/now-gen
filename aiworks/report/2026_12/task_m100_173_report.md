# 최종 결과보고서 — JPA 공개 타입의 소비자 컴파일 의존 계약 명시 (#173)

- **GitHub Issue:** NowOne/now-msa #173 (상위 #165, JPA-02) — https://github.com/NowOne/now-msa/issues/173
- **마일스톤:** V1.0.0 (`m100`)
- **작업 브랜치 / 기준 커밋:** `local/task173` / `d8bb18920` (`devel`, #172 통합 후)
- **모드:** Interactive — 작업지시자 `173 진행 해줘` + 승인 질문 응답(`compileOnlyApi` 설계 선택, `Stage 1~5 일괄 승인`)
- **작성일:** 2026-12-04
- **상태:** **최종 승인 대기.** 통합(merge)·push·Issue 종료는 수행하지 않았다.

## 1. 결함과 해결

| # | 결함 | 해결 |
| --- | --- | --- |
| 1 | `now-cm-data-jpa`가 공개 시그니처로 노출하는 Spring Data·Jakarta Persistence 타입을 `implementation`으로 선언해 **소비자의 컴파일 클래스패스에 제공하지 않는다** | 두 의존을 **`compileOnlyApi`**로 전환해 소비자의 컴파일 클래스패스에 노출 |
| 2 | 소비자 전제(직접 선언)가 문서화되지 않음 | 매뉴얼 §23에 공개 타입 목록·컴파일/런타임 전제·검증 절차 문서화 |
| 3 | 소비자 컴파일 계약을 **검증할 방법이 없음** | `scripts/consumer-compile-check` 최소 소비 프로젝트로 저장소 안에서 재현 가능한 검증 확보 |

## 2. 확정된 계약

1. **공개 타입** — `now-cm-data-jpa`는 Spring Data(`Page`, `Pageable`, `Sort`, `Specification`, `JpaRepository`, `JpaSpecificationExecutor`, `SimpleJpaRepository`, `NoRepositoryBean`)와 Jakarta Persistence(`EntityManager`, `Query`, `TypedQuery`, `Criteria*`, `JoinType`, `AttributeConverter`) 타입을 공개 시그니처로 노출한다.
2. **의존 스코프** — `spring-data-jpa`·`jakarta.persistence-api`는 **`compileOnlyApi`**. 소비자의 **컴파일 클래스패스에는 포함되고 런타임에는 포함되지 않는다.**
3. **소비자 전제(컴파일)** — 소비자는 `now-cm-data-jpa` 하나만 선언해도 공개 API가 컴파일된다.
4. **소비자 전제(런타임)** — 런타임에는 해당 타입이 제공되지 않으므로 소비자와 실행 환경이 직접 제공해야 한다. 저장소의 모든 JPA 소비 모듈은 `spring-data-jpa`·`hibernate-core`를 직접 선언하고, 실행 서버는 `spring-boot-starter-data-jpa`를 사용한다. **Maven 소비자는 POM `compile` 스코프로 런타임에도 받는다.**
5. **`implementation` 유지** — `jakarta.annotation-api`, `jakarta.validation-api`, `modelmapper`, `zero-allocation-hashing`. `jakarta.validation-api`는 엔티티 필드 애노테이션으로 런타임 참조되므로 유지가 맞다.
6. **조정 범위** — `now-cm-repository`·`now-cm-data`는 Spring Data·Jakarta Persistence 타입을 노출하지 않으므로 조정 대상이 아니다.
7. **불변** — 공개 API 시그니처, 엔티티 매핑, 도메인 로직, DBML, 소비자 모듈의 의존 선언, `settings.gradle`을 변경하지 않았다.

## 3. 단계별 커밋

| Stage | 커밋 | 내용 |
| --- | --- | --- |
| Stage 1 | `78da5cbff` | 기준선 측정, 최소 소비 프로젝트 신규, **컴파일 실패(RED) 재현** |
| Stage 2 | `15cf508b1` | `compileOnlyApi` 전환, 테스트 의존 명시, **최소 소비 컴파일 성공(GREEN)**, 소비 모듈 컴파일 확인 |
| Stage 3 | `cd4d4aa73` | 배포 POM·GMM 스코프 매핑 확인, 런타임 전제 충족 정적 확인 |
| Stage 4 | `2f6dd2427` | 매뉴얼 §23·이력 1.10, 회귀, Graphify 갱신 |
| Stage 5 | (이 커밋) | 최종 결과보고서, `aiworks/todos` 갱신 |

## 4. 검증 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-cm:now-cm-data-jpa:test` | 0 | **118건** / 실패 0 / 오류 0 / 건너뜀 0 (기준선과 동일) |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 | 통과 |
| `:now-cm:now-cm-data-jpa:compileJava` | 0 | 통과 |
| `-p scripts/consumer-compile-check compileJava --offline` (Stage 1, `implementation` 상태) | **1 (기대)** | 컴파일 실패 — `jakarta.persistence`·`org.springframework.data` 패키지 미해결 |
| `-p scripts/consumer-compile-check compileJava --offline` (Stage 2~, `compileOnlyApi` 상태) | **0 (기대)** | **컴파일 성공** |
| `publishToMavenLocal` 4개 모듈 | 0 | 로컬 게시 성공(원격 없음) |
| 소비 모듈 `compileJava` 10개(now-cms·now-share·now-am·now-hr·now-login·now-ct·now-corp) | 0 | 전부 통과 |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 0 | 40,467 nodes / 95,956 edges / 2,193 communities, HTML 0건 |

- **신규 실패 0, 기준선 초과 실패 0.**
- 운영 DDL, GenTest, 관리자 서버 테스트, 전체 스위트, `build` 작업, 원격 게시·배포는 수행하지 않았다.

## 5. 배포 산출물 증거

| 산출물 | 이전(`implementation`) | 현재(`compileOnlyApi`) |
| --- | --- | --- |
| POM `spring-data-jpa`·`jakarta.persistence-api` | `runtime` | **`compile`** |
| GMM `apiElements` | 미포함 | **포함** |
| GMM `runtimeElements` | 미포함 | 미포함 |
| 소비자 `compileClasspath` | 미포함(직접 선언 필요) | **포함** |
| 소비자 `runtimeClasspath` | 미포함 | 미포함(전제 유지) |

## 6. 변경 파일 (추적 15개)

- `now-cm/now-cm-data-jpa/build.gradle`
- `scripts/consumer-compile-check/settings.gradle`, `build.gradle`, `README.md`, `src/main/java/com/nowone/cm/data/jpa/consumer/ConsumerCompileContract.java` (신규 4개)
- `docs/manual/persistence-jpa-guide.md` (§23 + 이력 1.10)
- `aiworks/plans/2026_12/task_m100_173.md`, `aiworks/plans/2026_12/task_m100_173_impl.md`
- `aiworks/working/2026_12/task_m100_173_stage1.md` ~ `task_m100_173_stage5.md`
- `aiworks/report/2026_12/task_m100_173_report.md`, `aiworks/todos/2026_12/todo_20261204.md`

`.scratch/workflow/state/task_github_173.md`는 Git 무시 로컬 상태 파일이다. `graphify-out/` 산출물도 Git 무시이며 커밋하지 않았다.

## 7. 한계와 위험

1. **배포 전 검증** — 로컬 `mavenLocal` 게시 기반이며 실제 배포 리포지토리 반영 결과가 아니다.
2. **외부 소비자 환경 미검증** — 다른 BOM·다른 spring-data-jpa 버전을 쓰는 외부 소비자는 보증 대상이 아니다.
3. **Gradle/Maven 런타임 차이** — Maven 소비자는 POM `compile` 스코프로 런타임에도 타입을 받고, Gradle 소비자는 컴파일에만 받는다. 문서화만 했고 런타임 차이를 해소하지는 않았다.
4. **최소 소비 검증의 범위** — 엔티티 클래스는 참조하지 않았다(엔티티의 `jakarta.validation` 애노테이션 타입 경로를 분리하기 위해). 엔티티를 상속하는 소비자의 컴파일 계약은 별도 검증이 필요하다.
5. **런타임 전제 유지** — Gradle 소비자에게는 spring-data-jpa·jakarta.persistence-api의 런타임 제공이 여전히 소비자의 책임이다. 저장소 내부는 충족하지만 외부 소비자에 대한 가이드 제공은 매뉴얼 문서로만 한다.

## 8. 후속 항목(별도 승인 필요)

1. `now-cm-data-jpa`를 사용하는 외부 프로젝트에 대한 런타임 제공 가이드를 배포 문서로 제공한다.
2. 엔티티 클래스를 상속하는 소비자의 컴파일 계약(애노테이션 타입 경로)을 별도 검증으로 다룬다.
3. 다른 공통 모듈이 Spring Data·Jakarta Persistence 타입을 공개 노출하게 되면 같은 `compileOnlyApi` 규칙을 적용한다.

## 9. 승인 요청

- **최종 결과 승인**을 요청한다.
- **통합(merge) → `local/devel`**, **`git push`**, **GitHub Issue #173 종료**는 각각 **별도 승인 대상**이며 현재 미수행 상태다.
