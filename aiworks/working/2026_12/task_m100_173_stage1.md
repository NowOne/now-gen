# Stage 1 완료보고서 — 기준선과 최소 소비 컴파일 실패(RED) 재현 (#173)

- **GitHub Issue / 마일스톤:** NowOne/now-msa #173 (상위 #165, JPA-02), V1.0.0 (`m100`)
- **브랜치 / 기준 커밋:** `local/task173` / `d8bb18920`
- **단계:** Stage 1 / 5 (기준선 + 최소 소비 프로젝트 + RED 재현)
- **실행일:** 2026-12-04
- **상태:** 완료. 의존 스코프는 아직 변경하지 않았다.

## 1. 수행 내용

1. 작업 트리 확인 — 미커밋 변경 없음(계획·구현계획서 신규 파일만).
2. 사전 dry-run 후 기준선 측정.
3. 공개 타입 인벤토리 확정 및 조정 범위 확인.
4. 최소 소비 프로젝트 `scripts/consumer-compile-check/` 신규 작성.
5. 로컬 게시 후 최소 소비 프로젝트 컴파일 → **실패(RED) 재현**.

## 2. 검증 명령과 결과

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `:now-cm:now-cm-data-jpa:test` | 0 | **118건** / 실패 0 / 오류 0 / 건너뜀 0 |
| `:now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0 | 통과 |
| `:now-cm:now-cm-cmm:publishToMavenLocal` 외 3개 모듈 `publishToMavenLocal` | 0 | 로컬 게시 성공(원격 게시 없음) |
| `-p scripts/consumer-compile-check compileJava --offline` | **1 (기대)** | **컴파일 실패 — 결함 재현** |

> dry-run 출력과 실행 증거는 구분해 기록했다. 과거 모듈 건수는 참고치이며 이 기준선의 근거로 쓰지 않는다.

## 3. 공개 타입 인벤토리와 조정 범위

- `now-cm-data-jpa`가 공개 시그니처로 노출하는 타입:
  - **Spring Data** — `Page`, `Pageable`, `Sort`, `Specification`, `JpaRepository`, `JpaSpecificationExecutor`, `SimpleJpaRepository`, `NoRepositoryBean`
  - **Jakarta Persistence** — `EntityManager`, `Query`, `TypedQuery`, `CriteriaBuilder`, `CriteriaQuery`, `Root`, `From`, `Path`, `Predicate`, `Expression`, `FetchParent`, `JoinType`, `AttributeConverter`/`@Converter`
- **범위 확인:** `now-cm-repository`·`now-cm-data`는 Spring Data·Jakarta Persistence 타입을 **import 자체 하지 않는다** → 공개 노출 타입이 없으므로 **조정 대상은 `now-cm-data-jpa` 하나**로 한정된다.

## 4. RED 재현 결과

현재 POM(`~/.m2/repository/com/nowone/now-cm-data-jpa/1.0.0-SNAPSHOT/*.pom`)에서 `spring-data-jpa`와 `jakarta.persistence-api`는 **`runtime` 스코프**로 기록되어 있다(`implementation`의 POM 매핑). 따라서 소비자의 **컴파일** 클래스패스에 들어가지 않는다.

최소 소비 프로젝트(`now-cm-data-jpa` 하나만 선언, spring-data-jpa·jakarta.persistence-api 직접 선언 없음)의 컴파일 실패 로그:

```
ConsumerCompileContract.java:7: error: package jakarta.persistence does not exist
ConsumerCompileContract.java:9: error: package jakarta.persistence.criteria does not exist
ConsumerCompileContract.java:15: error: package org.springframework.data.domain does not exist
ConsumerCompileContract.java:18: error: package org.springframework.data.jpa.domain does not exist
... cannot find symbol: class Pageable / Page / EntityManager / Specification ...
```

즉 **라이브러리가 공개 API로 노출하는 타입을 소비자가 볼 수 없다.** 이는 §1.3의 실패 모드 1(새 소비자의 컴파일 실패)의 실측 증거다.

## 5. 변경 파일

- `scripts/consumer-compile-check/settings.gradle` (신규)
- `scripts/consumer-compile-check/build.gradle` (신규)
- `scripts/consumer-compile-check/README.md` (신규)
- `scripts/consumer-compile-check/src/main/java/com/nowone/cm/data/jpa/consumer/ConsumerCompileContract.java` (신규)
- `aiworks/plans/2026_12/task_m100_173.md`, `aiworks/plans/2026_12/task_m100_173_impl.md`

## 6. 위험·미해결 사항

- 로컬 `publishToMavenLocal`은 **로컬 저장소만** 변경한다(원격 게시는 하지 않는다).
- 최소 소비 프로젝트는 저장소 본 빌드에 포함하지 않아 본 빌드에는 영향을 주지 않는다.

## 7. 다음 단계

**Stage 2 착수.** `spring-data-jpa`·`jakarta.persistence-api`를 `compileOnlyApi`로 전환하고, 같은 최소 소비 프로젝트가 컴파일 성공하는지(GREEN) 확인한다.
